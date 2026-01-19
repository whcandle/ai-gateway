package com.mg.aigateway.service;

import com.mg.aigateway.config.GatewayConfig;
import com.mg.aigateway.config.TemplateSpec;
import com.mg.aigateway.dto.AiProcessRequest;
import com.mg.aigateway.dto.AiProcessResponse;
import com.mg.aigateway.dto.PipelineRequest;
import com.mg.aigateway.dto.PipelineResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class GatewayService {

  private final DeviceAuthService auth;
  private final IdempotencyStore idem;
  private final PipelineClient pipelineClient;
  private final ConcurrencyGate gate;
  private final GatewayConfig cfg;
  private final TemplateConfigService templateConfigService;

  private final int pipelineTimeoutSeconds;

  public GatewayService(
          DeviceAuthService auth,
          IdempotencyStore idem,
          PipelineClient pipelineClient,
          GatewayConfig cfg,
          TemplateConfigService templateConfigService,
          @Value("${pipeline.timeoutSeconds:30}") int pipelineTimeoutSeconds
  ) {
    this.auth = auth;
    this.idem = idem;
    this.pipelineClient = pipelineClient;
    this.cfg = cfg;
    this.templateConfigService = templateConfigService;
    this.pipelineTimeoutSeconds = pipelineTimeoutSeconds;
    this.gate = new ConcurrencyGate(cfg.getMaxConcurrent());
  }

  public Map<String, Object> health() {
    return Map.of(
            "ok", true,
            "time", OffsetDateTime.now().toString()
    );
  }

  public AiProcessResponse process(String deviceId, String idempotencyKey, AiProcessRequest req) {
    // 1) auth
    if (!auth.allow(deviceId)) {
      return AiProcessResponse.fail("UNAUTHORIZED", "device not allowed", Map.of("deviceId", deviceId));
    }

    // 2) compute idem key (允许 header 缺省，但不推荐)
    String idemKey = (idempotencyKey == null || idempotencyKey.isBlank())
            ? (req.getSessionId() + "#" + req.getAttemptIndex() + "#" + req.getTemplateId())
            : idempotencyKey;

    // 3) hit cache result
    var cached = idem.getResult(idemKey);
    if (cached.isPresent()) {
      return cached.get(); // 不占并发名额
    }

    // 4) lock in-progress
    String requestId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    var lockRes = idem.tryLock(idemKey, requestId, cfg.getIdempotencyLockTtlSeconds());
    if (!lockRes.acquired()) {
      return AiProcessResponse.fail(
              "IDEMPOTENCY_IN_PROGRESS",
              "same idempotency-key is processing",
              Map.of("idempotencyKey", idemKey, "requestId", lockRes.existingRequestId())
      );
    }

    long start = System.currentTimeMillis();
    boolean entered = false;

    try {
      // 5) concurrency gate
      entered = gate.tryEnter();
      if (!entered) {
        idem.releaseLock(idemKey, requestId);
        return AiProcessResponse.fail("AI_BUSY", "AI service is busy, please retry", Map.of());
      }

      // 6) load FULL template from TemplateConfig
      TemplateSpec tpl = templateConfigService.findEnabled(req.getTemplateId())
        .orElse(null);
      if (tpl == null) {
        idem.releaseLock(idemKey, requestId);
        return AiProcessResponse.fail("INVALID_INPUT", "template not found or disabled", Map.of("templateId", req.getTemplateId()));
      }

      // 7) build pipeline request
      PipelineRequest preq = new PipelineRequest();
      preq.setRequestId(requestId);
      preq.setSessionId(req.getSessionId());
      preq.setAttemptIndex(req.getAttemptIndex());
      preq.setRawPath(req.getRawPath());

      Map<String, Object> template = new HashMap<>();
      template.put("templateId", tpl.getTemplateId());
      template.put("outputWidth", tpl.getOutputWidth());
      template.put("outputHeight", tpl.getOutputHeight());
      template.put("backgroundPath", tpl.getBackgroundPath());
      template.put("overlayPath", tpl.getOverlayPath());
      template.put("cropMode", tpl.getCropMode());

      Map<String, Object> safeArea = new HashMap<>();
      safeArea.put("x", tpl.getSafeArea().getX());
      safeArea.put("y", tpl.getSafeArea().getY());
      safeArea.put("w", tpl.getSafeArea().getW());
      safeArea.put("h", tpl.getSafeArea().getH());
      template.put("safeArea", safeArea);

      preq.setTemplate(template);

      // options/output 仍然允许设备端传（MVP）
      preq.setOptions(req.getOptions());
      preq.setOutput(req.getOutput());

      // 8) call pipeline
      PipelineResponse presp = pipelineClient.process(preq, pipelineTimeoutSeconds);

      long pipelineLatency = System.currentTimeMillis() - start;

      if (presp == null) {
        idem.releaseLock(idemKey, requestId);
        return AiProcessResponse.fail("PIPELINE_ERROR", "pipeline returned empty response", Map.of());
      }

      if (!presp.isOk()) {
        idem.releaseLock(idemKey, requestId);
        return AiProcessResponse.fail(
                "PIPELINE_ERROR",
                "pipeline failed",
                Map.of(
                        "pipelineError", presp.getError() == null ? null : presp.getError().getCode(),
                        "detail", presp.getError() == null ? null : presp.getError().getDetail()
                )
        );
      }

      // 9) success response
      Map<String, Object> meta = new HashMap<>();
      meta.put("deviceId", deviceId);
      meta.put("idempotencyKey", idemKey);
      meta.put("pipelineLatencyMs", pipelineLatency);
      meta.put("steps", presp.getSteps());

      AiProcessResponse out = AiProcessResponse.ok(requestId, presp.getPreviewUrl(), presp.getFinalUrl(), meta);

      // 10) cache + release lock
      idem.saveResult(idemKey, out, cfg.getIdempotencyResultTtlSeconds());
      idem.releaseLock(idemKey, requestId);

      return out;

    } catch (Exception e) {
      idem.releaseLock(idemKey, requestId);
      return AiProcessResponse.fail("INTERNAL_ERROR", "gateway internal error", Map.of("reason", safeMsg(e)));
    } finally {
      // ✅ 只有成功 enter 才 exit（避免计数错乱）
      if (entered) {
        try { gate.exit(); } catch (Exception ignore) {}
      }
    }
  }

  private String safeMsg(Throwable e) {
    if (e == null) return null;
    String m = e.getMessage();
    return (m == null || m.isBlank()) ? e.getClass().getSimpleName() : m;
  }
}
