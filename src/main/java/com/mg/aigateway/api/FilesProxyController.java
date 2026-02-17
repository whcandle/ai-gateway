package com.mg.aigateway.api;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.nio.charset.StandardCharsets;

/**
 * 反向代理 /files/** 到下游 pipeline 服务的 Controller。
 *
 * 要求：
 * - 不读取配置拼 baseUrl，必须使用注入的 pipelineWebClient（其 baseUrl 已在 WebClientConfig 中配置）。
 * - 透传部分响应头，并统一返回 ResponseEntity<byte[]>。
 */
@RestController
public class FilesProxyController {

  private final WebClient pipelineWebClient;

  public FilesProxyController(@Qualifier("pipelineWebClient") WebClient pipelineWebClient) {
    this.pipelineWebClient = pipelineWebClient;
  }

  // 反代采用 ResponseEntity<byte[]>，上游大文件通过 WebClientConfig 的 maxInMemorySize 进行控制（已调到 20MB）。
  @RequestMapping(value = "/files/**", method = RequestMethod.GET)
  public ResponseEntity<byte[]> proxyFiles(HttpServletRequest request) {
    // 构造相对 URI：requestURI[+ '?' + queryString]
    StringBuilder uriBuilder = new StringBuilder(request.getRequestURI());
    String query = request.getQueryString();
    if (query != null && !query.isBlank()) {
      uriBuilder.append("?").append(query);
    }
    String uri = uriBuilder.toString();

    try {
      Mono<ResponseEntity<byte[]>> mono = pipelineWebClient
        .get()
        .uri(uri)
        .exchangeToMono(resp -> {
          HttpHeaders headers = new HttpHeaders();
          HttpHeaders upstream = resp.headers().asHttpHeaders();

          // 透传指定响应头
          if (upstream.getContentType() != null) {
            headers.setContentType(upstream.getContentType());
          }
          copyHeader(upstream, headers, HttpHeaders.CACHE_CONTROL);
          copyHeader(upstream, headers, HttpHeaders.ETAG);
          copyHeader(upstream, headers, HttpHeaders.LAST_MODIFIED);
          copyHeader(upstream, headers, HttpHeaders.CONTENT_DISPOSITION);

          return resp.bodyToMono(byte[].class)
            .defaultIfEmpty(new byte[0])
            .map(body -> {
              headers.setContentLength(body.length);
              return new ResponseEntity<>(body, headers, resp.statusCode());
            });
        });

      return mono.block();
    } catch (Exception e) {
      // 任何异常都返回 502 JSON，避免泄露下游细节
      Map<String, Object> detail = new HashMap<>();
      detail.put("path", request.getRequestURI());
      detail.put("query", query);
      detail.put("message", e.getMessage());

      Map<String, Object> error = new HashMap<>();
      error.put("code", "PIPELINE_FILES_PROXY_FAILED");
      error.put("message", "pipeline files proxy failed");
      error.put("detail", detail);

      Map<String, Object> body = new HashMap<>();
      body.put("ok", false);
      body.put("error", error);

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      String json = toJsonError(body);
      byte[] buf = json.getBytes(StandardCharsets.UTF_8);
      headers.setContentLength(buf.length);

      return new ResponseEntity<>(buf, headers, HttpStatus.BAD_GATEWAY);
    }
  }

  private void copyHeader(HttpHeaders src, HttpHeaders dest, String name) {
    String value = src.getFirst(name);
    if (value != null) {
      dest.set(name, value);
    }
  }

  // 简单 JSON 序列化（避免引入 ObjectMapper），仅用于错误响应
  private String toJsonError(Map<String, Object> body) {
    // 这里只处理我们自己构造的结构，不做通用序列化
    @SuppressWarnings("unchecked")
    Map<String, Object> error = (Map<String, Object>) body.get("error");
    @SuppressWarnings("unchecked")
    Map<String, Object> detail = (Map<String, Object>) error.get("detail");

    String path = String.valueOf(detail.get("path"));
    String query = String.valueOf(detail.get("query"));
    String msg = String.valueOf(detail.get("message"));

    return "{\"ok\":false,\"error\":{\"code\":\"PIPELINE_FILES_PROXY_FAILED\",\"message\":\"pipeline files proxy failed\",\"detail\":{" +
      "\"path\":\"" + escapeJson(path) + "\"," +
      "\"query\":\"" + escapeJson(query) + "\"," +
      "\"message\":\"" + escapeJson(msg) + "\"" +
      "}}}";
  }

  private String escapeJson(String s) {
    if (s == null) return "";
    return s.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}

