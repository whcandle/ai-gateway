package com.mg.aigateway.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class WebClientConfig {

  @Bean
  public WebClient pipelineWebClient(
          @Value("${pipeline.baseUrl:http://localhost:9002}") String baseUrl,
          @Value("${pipeline.timeoutSeconds:30}") long timeoutSeconds
  ) {
    HttpClient httpClient = HttpClient.create()
            .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) Duration.ofSeconds(5).toMillis())
            .responseTimeout(Duration.ofSeconds(timeoutSeconds))
            .doOnConnected(conn -> conn
                    .addHandlerLast(new ReadTimeoutHandler((int) timeoutSeconds))
                     .addHandlerLast(new WriteTimeoutHandler((int) timeoutSeconds)));

    // 仅针对 pipelineWebClient 调整 in-memory buffer 上限为 20MB
    ExchangeStrategies strategies = ExchangeStrategies.builder()
      .codecs(c -> c
        .defaultCodecs()
        .maxInMemorySize(20 * 1024 * 1024))
      .build();

    return WebClient.builder()
            .baseUrl(baseUrl)
            .clientConnector(new ReactorClientHttpConnector(httpClient))
            .exchangeStrategies(strategies)
            .build();
  }
}
