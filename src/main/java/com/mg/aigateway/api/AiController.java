package com.mg.aigateway.api;

import com.mg.aigateway.dto.AiProcessRequest;
import com.mg.aigateway.dto.AiProcessResponse;
import com.mg.aigateway.service.GatewayService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai/v1")
public class AiController {

  private final GatewayService gateway;

  public AiController(GatewayService gateway) {
    this.gateway = gateway;
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return gateway.health();
  }

  @PostMapping("/process")
  public AiProcessResponse process(
    @RequestHeader(name = "X-Device-Id") String deviceId,
    @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
    @Valid @RequestBody AiProcessRequest req
  ) {
    return gateway.process(deviceId, idempotencyKey, req);
  }
}
