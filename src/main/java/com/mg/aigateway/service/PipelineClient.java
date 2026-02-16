package com.mg.aigateway.service;

import com.mg.aigateway.dto.PipelineRequest;
import com.mg.aigateway.dto.PipelineResponse;
import com.mg.aigateway.dto.PipelineV2Request;
import com.mg.aigateway.dto.PipelineV2Response;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
public class PipelineClient {

  private final WebClient pipelineWebClient;

  public PipelineClient(@Qualifier("pipelineWebClient") WebClient pipelineWebClient) {
    this.pipelineWebClient = pipelineWebClient;
  }

  /**
   * v1 接口调用（保持不变）：调用 /pipeline/v1/process。
   */
  public PipelineResponse process(PipelineRequest req, int timeoutSeconds) {
    return pipelineWebClient.post()
      .uri("/pipeline/v1/process")
      .bodyValue(req)
      .retrieve()
      .bodyToMono(PipelineResponse.class)
      .timeout(Duration.ofSeconds(timeoutSeconds))
      .onErrorResume(Mono::error)
      .block();
  }

  /**
   * v2 接口调用：调用 /pipeline/v2/process（JSON + rawPath）。
   *
   * 不引入 multipart，沿用现有 WebClient/timeout 风格。
   */
  public PipelineV2Response processV2(PipelineV2Request req, int timeoutSeconds) {
    return pipelineWebClient.post()
      .uri("/pipeline/v2/process")
      .bodyValue(req)
      .retrieve()
      .bodyToMono(PipelineV2Response.class)
      .timeout(Duration.ofSeconds(timeoutSeconds))
      .onErrorResume(Mono::error)
      .block();
  }
}

