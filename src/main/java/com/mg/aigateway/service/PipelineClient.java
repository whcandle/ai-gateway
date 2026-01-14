package com.mg.aigateway.service;

import com.mg.aigateway.dto.PipelineRequest;
import com.mg.aigateway.dto.PipelineResponse;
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

  public PipelineResponse process(PipelineRequest req, int timeoutSeconds) {
    return pipelineWebClient.post()
      .uri("/pipeline/v1/process")
      .bodyValue(req)
      .retrieve()
      .bodyToMono(PipelineResponse.class)
      .timeout(Duration.ofSeconds(timeoutSeconds))
      .onErrorResume(ex -> Mono.error(ex))
      .block();
  }
}
