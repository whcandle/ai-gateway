package com.mg.aigateway.service;

import com.mg.aigateway.config.GatewayConfig;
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
import java.util.concurrent.TimeoutException;

@Service
public class GatewayService {

  private final DeviceAuthService auth;
  private final IdempotencyStore idem;
  private final PipelineClient pipelineClient;
  private final ConcurrencyGate gate;
  private final GatewayConfig cfg;

  private final int pipelineTimeoutSeconds;

  public GatewayService(
          DeviceAuthService auth,
          IdempotencyStore idem,
          PipelineClient pipelineClient,
          GatewayConfig cfg,
          @Value("${pipeline.timeoutSeconds:30}") int pipelineTimeoutSeconds
  ) {
    this.auth = auth;
    this.idem = idem;
    this.pipelineClient = pipelineClient;
    this.cfg = cfg;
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

      // 6) build pipeline request
      PipelineRequest preq = new PipelineRequest();
      preq.setRequestId(requestId);
      preq.setSessionId(req.getSessionId());
      preq.setAttemptIndex(req.getAttemptIndex());
      preq.setRawPath(req.getRawPath());

      // template 结构直接按你 pipeline 需要的字段拼出来（MVP 先透传最小）
//      Map<String, Object> template = new HashMap<>();
//      template.put("templateId", req.getTemplateId());
//      // TODO: 后续从 Fleet 拉完整 template（outputWidth/Height, safeArea, bg/overlayPath, cropMode）
//      preq.setTemplate(template);


      // ✅ 直接透传（优先用 req.template；没有则兜底最小）
      if (req.getTemplate() != null && !req.getTemplate().isEmpty()) {
        preq.setTemplate(req.getTemplate());
      } else {
        // 兜底：仍然会 422（因为 pipeline 缺必填字段），但能提示你必须传完整 template
        Map<String, Object> template = new HashMap<>();
        template.put("templateId", req.getTemplateId());
        preq.setTemplate(template);
      }



      preq.setOptions(req.getOptions());
      preq.setOutput(req.getOutput());

      // 7) call pipeline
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

      // 8) success response
      Map<String, Object> meta = new HashMap<>();
      meta.put("deviceId", deviceId);
      meta.put("idempotencyKey", idemKey);
      meta.put("pipelineLatencyMs", pipelineLatency);
      meta.put("steps", presp.getSteps());

      AiProcessResponse out = AiProcessResponse.ok(requestId, presp.getPreviewUrl(), presp.getFinalUrl(), meta);

      // 9) save result + release lock
      idem.saveResult(idemKey, out, cfg.getIdempotencyResultTtlSeconds());
      idem.releaseLock(idemKey, requestId);

      return out;

    } catch (RuntimeException e) {
      // ✅ WebClient/Mono.timeout/.block 超时通常会被包在 RuntimeException 的 cause 链里
      if (isTimeout(e)) {
        idem.releaseLock(idemKey, requestId);
        return AiProcessResponse.fail("TIMEOUT", "pipeline timeout", Map.of("timeoutSeconds", pipelineTimeoutSeconds));
      }
      idem.releaseLock(idemKey, requestId);
      return AiProcessResponse.fail("INTERNAL_ERROR", "gateway internal error", Map.of("reason", safeMsg(e)));
    } catch (Exception e) {
      // 其他异常
      idem.releaseLock(idemKey, requestId);
      return AiProcessResponse.fail("INTERNAL_ERROR", "gateway internal error", Map.of("reason", safeMsg(e)));
    } finally {
      // ✅ 只有成功 enter 才 exit（避免计数错乱）
      if (entered) {
        try { gate.exit(); } catch (Exception ignore) {}
      }
    }
  }

  private boolean isTimeout(Throwable e) {
    Throwable c = e;
    while (c != null) {
      if (c instanceof TimeoutException) return true;
      String name = c.getClass().getName();
      // netty 常见超时异常（运行时）
      if ("io.netty.handler.timeout.ReadTimeoutException".equals(name)) return true;
      if ("io.netty.handler.timeout.WriteTimeoutException".equals(name)) return true;
      // block(Duration) 的典型超时信息
      String msg = c.getMessage();
      if (msg != null && msg.toLowerCase().contains("timeout")) return true;

      c = c.getCause();
    }
    return false;
  }

  private String safeMsg(Throwable e) {
    if (e == null) return null;
    String m = e.getMessage();
    return (m == null || m.isBlank()) ? e.getClass().getSimpleName() : m;
  }
}
