package com.mg.aigateway.service;

import com.mg.aigateway.config.GatewayConfig;
import com.mg.aigateway.config.TemplateSpec;
import com.mg.aigateway.dto.AiProcessRequest;
import com.mg.aigateway.dto.AiProcessResponse;
import com.mg.aigateway.dto.AiV2ProcessRequest;
import com.mg.aigateway.dto.AiV2ProcessResponse;
import com.mg.aigateway.dto.PipelineRequest;
import com.mg.aigateway.dto.PipelineResponse;
import com.mg.aigateway.dto.PipelineV2Request;
import com.mg.aigateway.dto.PipelineV2Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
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

  /**
   * V2 网关入口：调用 pipeline /pipeline/v2/process。
   *
   * 要求：
   * - 复用 v1 的鉴权 / 幂等缓存 / in-progress 锁 / 并发闸门 / 超时兜底 / 统一错误结构骨架（不破坏 v1）。
   * - v2 默认幂等 key：如果 idempotencyKey 为空，则使用 sessionId#attemptIndex#templateCode@versionSemver。
   * - v2 调用 pipeline：PipelineV2Request(templateCode, versionSemver, downloadUrl, checksumSha256, rawPath)。
   * - 将 pipeline v2 响应映射为 AiV2ProcessResponse，meta 中至少包含 timing/template/notes。
   * - pipeline 返回 ok=false 时，返回 ok=false，错误结构走 ErrorBody，不透出本地路径。
   * - previewUrl/finalUrl 统一网关化：始终使用网关 baseUrl + /files/...。
   */
  public AiV2ProcessResponse processV2(String deviceId, String idempotencyKey, AiV2ProcessRequest req, String gatewayBaseUrl) {
    // 1) auth（与 v1 保持一致）
    if (!auth.allow(deviceId)) {
      return AiV2ProcessResponse.fail("UNAUTHORIZED", "device not allowed", Map.of("deviceId", deviceId));
    }

    // 2) compute idem key（v2 默认：sessionId#attemptIndex#templateCode@versionSemver）
    String idemKey = (idempotencyKey == null || idempotencyKey.isBlank())
      ? (req.getSessionId()
        + "#" + req.getAttemptIndex()
        + "#" + req.getTemplateCode()
        + "@" + req.getVersionSemver())
      : idempotencyKey;

    // 3) hit cache result（复用 v1 的幂等缓存骨架，但使用独立的 v2 结果仓库）
    var cached = idem.getResultV2(idemKey);
    if (cached.isPresent()) {
      return cached.get(); // 不占并发名额
    }

    // 4) lock in-progress（与 v1 相同逻辑）
    String requestId = "req_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    var lockRes = idem.tryLock(idemKey, requestId, cfg.getIdempotencyLockTtlSeconds());
    if (!lockRes.acquired()) {
      return AiV2ProcessResponse.fail(
        "IDEMPOTENCY_IN_PROGRESS",
        "same idempotency-key is processing",
        Map.of("idempotencyKey", idemKey, "requestId", lockRes.existingRequestId())
      );
    }

    long start = System.currentTimeMillis();
    boolean entered = false;

    try {
      // 5) concurrency gate（与 v1 相同，避免 pipeline 过载）
      entered = gate.tryEnter();
      if (!entered) {
        idem.releaseLock(idemKey, requestId);
        return AiV2ProcessResponse.fail("AI_BUSY", "AI service is busy, please retry", Map.of());
      }

      // 6) build pipeline v2 request（直接映射 AiV2ProcessRequest → PipelineV2Request）
      PipelineV2Request preq = new PipelineV2Request();
      preq.setTemplateCode(req.getTemplateCode());
      preq.setVersionSemver(req.getVersionSemver());
      preq.setDownloadUrl(req.getDownloadUrl());
      preq.setChecksumSha256(req.getChecksumSha256());
      preq.setRawPath(req.getRawPath());
      // options 目前可留空，后续可扩展：preq.setOptions(...);

      // 7) call pipeline v2
      PipelineV2Response presp = pipelineClient.processV2(preq, pipelineTimeoutSeconds);
      long pipelineLatency = System.currentTimeMillis() - start;

      if (presp == null) {
        idem.releaseLock(idemKey, requestId);
        return AiV2ProcessResponse.fail("PIPELINE_ERROR", "pipeline v2 returned empty response", Map.of());
      }

      if (!presp.isOk()) {
        // pipeline v2 自身带 error 结构，按统一格式透传，但不泄露本地路径
        String pipelineCode = presp.getError() == null ? null : presp.getError().getCode();
        // 不直接透传 detail，避免暴露 D:/ 等本地路径
        Map<String, Object> detail = Map.of(
          "pipelineError", pipelineCode
        );
        idem.releaseLock(idemKey, requestId);
        return AiV2ProcessResponse.fail("PIPELINE_ERROR", "pipeline v2 failed", detail);
      }

      // 8) 构建 meta：汇总 pipeline v2 的 timing/template/notes 等
      Map<String, Object> meta = new HashMap<>();
      meta.put("deviceId", deviceId);
      meta.put("idempotencyKey", idemKey);
      meta.put("pipelineLatencyMs", pipelineLatency);
      meta.put("timing", presp.getTiming());
      meta.put("warnings", presp.getWarnings());
      meta.put("notes", presp.getNotes());
      if (presp.getTemplate() != null) {
        Map<String, Object> tplInfo = new HashMap<>();
        tplInfo.put("templateCode", presp.getTemplate().getTemplateCode());
        tplInfo.put("versionSemver", presp.getTemplate().getVersionSemver());
        tplInfo.put("manifestVersion", presp.getTemplate().getManifestVersion());
        meta.put("template", tplInfo);
      }

      // 使用 pipeline v2 的 jobId 作为 requestId，便于链路排查
      requestId = presp.getJobId();
      String previewUrlRaw = presp.getOutputs() == null ? null : presp.getOutputs().getPreviewUrl();
      String finalUrlRaw   = presp.getOutputs() == null ? null : presp.getOutputs().getFinalUrl();

      // 9) URL 网关化：确保返回的 URL 始终以网关域名 + /files/... 形式存在
      String previewUrl = normalizeToGatewayUrl(gatewayBaseUrl, previewUrlRaw);
      String finalUrl   = normalizeToGatewayUrl(gatewayBaseUrl, finalUrlRaw);

      AiV2ProcessResponse out = AiV2ProcessResponse.ok(requestId, previewUrl, finalUrl, meta);

      // 10) cache + release lock（与 v1 相似，但使用 v2 结果类型）
      idem.saveResultV2(idemKey, out, cfg.getIdempotencyResultTtlSeconds());
      idem.releaseLock(idemKey, requestId);

      return out;

    } catch (Exception e) {
      idem.releaseLock(idemKey, requestId);
      return AiV2ProcessResponse.fail("INTERNAL_ERROR", "gateway internal error", Map.of("reason", safeMsg(e)));
    } finally {
      if (entered) {
        try { gate.exit(); } catch (Exception ignore) {}
      }
    }
  }

  /**
   * 将 pipeline 返回的 URL 规范化为：gatewayBaseUrl + /files/...
   * - 如果是相对路径且以 /files/ 开头：直接拼接 baseUrl。
   * - 如果是绝对 URL：http://host:port/...：取 path，从 /files/ 开始，并拼 baseUrl。
   * - 其他情况：尽量提取 /files/ 段；若无法提取，则原样返回。
   */
  private String normalizeToGatewayUrl(String gatewayBaseUrl, String pipelineUrl) {
    if (pipelineUrl == null || pipelineUrl.isBlank()) {
      return pipelineUrl;
    }

    String path = pipelineUrl;
    try {
      if (pipelineUrl.startsWith("http://") || pipelineUrl.startsWith("https://")) {
        URI uri = URI.create(pipelineUrl);
        path = uri.getPath();
      }
    } catch (Exception ignored) {
      // 保留原始 path，尽量不影响主流程
      path = pipelineUrl;
    }

    // 尝试从 /files/ 之后截取
    int idx = path.indexOf("/files/");
    if (idx >= 0) {
      path = path.substring(idx);
    }

    if (!path.startsWith("/")) {
      path = "/" + path;
    }

    // 如果没有 baseUrl，则返回相对路径（用于特殊测试场景）
    if (gatewayBaseUrl == null || gatewayBaseUrl.isBlank()) {
      return path;
    }

    String base = gatewayBaseUrl.endsWith("/") ? gatewayBaseUrl.substring(0, gatewayBaseUrl.length() - 1) : gatewayBaseUrl;
    return base + path;
  }
}
