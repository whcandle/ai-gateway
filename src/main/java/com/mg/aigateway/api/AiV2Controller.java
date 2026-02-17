package com.mg.aigateway.api;

import com.mg.aigateway.dto.AiV2ProcessRequest;
import com.mg.aigateway.dto.AiV2ProcessResponse;
import com.mg.aigateway.service.GatewayService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * V2 API Controller
 *
 * 提供 /ai/v2/process 接口，委托给 GatewayService.processV2(...)
 */
@RestController
@RequestMapping("/ai/v2")
public class AiV2Controller {

  private final GatewayService gateway;

  public AiV2Controller(GatewayService gateway) {
    this.gateway = gateway;
  }

  /**
   * V2 处理接口
   *
   * @param deviceId       设备 ID（请求头，与 v1 保持一致：X-Device-Id）
   * @param idempotencyKey 幂等性键（请求头，可选，允许为空，由 service 决定实际使用的 key）
   * @param req            处理请求
   * @param request        HttpServletRequest，用于计算网关 baseUrl（支持 X-Forwarded-*）
   * @return 处理响应（由 GatewayService 调用 pipeline v2 返回）
   */
  @PostMapping("/process")
  public AiV2ProcessResponse process(
    @RequestHeader(name = "X-Device-Id") String deviceId,
    @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
    @Valid @RequestBody AiV2ProcessRequest req,
    HttpServletRequest request
  ) {
    // 计算网关 baseUrl：优先使用 X-Forwarded-Proto + X-Forwarded-Host，其次使用本地 scheme/host/port
    String baseUrl = resolveBaseUrl(request);
    return gateway.processV2(deviceId, idempotencyKey, req, baseUrl);
  }

  private String resolveBaseUrl(HttpServletRequest request) {
    String proto = request.getHeader("X-Forwarded-Proto");
    String host = request.getHeader("X-Forwarded-Host");

    if (proto != null && !proto.isBlank() && host != null && !host.isBlank()) {
      return proto + "://" + host;
    }

    String scheme = request.getScheme();
    String serverName = request.getServerName();
    int port = request.getServerPort();

    boolean isDefaultPort = ("http".equalsIgnoreCase(scheme) && port == 80)
      || ("https".equalsIgnoreCase(scheme) && port == 443);

    if (isDefaultPort) {
      return scheme + "://" + serverName;
    }
    return scheme + "://" + serverName + ":" + port;
  }
}
