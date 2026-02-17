package com.mg.aigateway.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mg.aigateway.dto.AiV2ProcessRequest;
import com.mg.aigateway.dto.AiV2ProcessResponse;
import com.mg.aigateway.service.GatewayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * V2 Controller 测试
 *
 * 验证：
 * 1. 路由存在且可访问
 * 2. 请求体解析正常并能调用 GatewayService
 * 3. 返回 ok=true 且字段按 GatewayService 返回值映射
 */
@SpringBootTest
@AutoConfigureMockMvc
class AiV2ControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockBean
  private GatewayService gatewayService;

  @Test
  void testProcessV2_ReturnsOk() throws Exception {
    // 构建请求
    AiV2ProcessRequest request = new AiV2ProcessRequest();
    request.setSessionId("test_session_001");
    request.setAttemptIndex(0);
    request.setTemplateCode("tpl_001");
    request.setVersionSemver("0.1.0");
    request.setDownloadUrl("http://example.com/template.zip");
    request.setChecksumSha256("dummy_checksum");
    request.setRawPath("D:/path/to/raw/image.jpg");

    // 模拟 GatewayService 返回
    AiV2ProcessResponse mockResp = AiV2ProcessResponse.ok(
      "job_123",
      "http://localhost:8081/files/preview/job_123/preview.png",
      "http://localhost:8081/files/final/job_123/final.png",
      Map.of("foo", "bar")
    );
    given(gatewayService.processV2(eq("kiosk-001"), eq("test_key_001"), any(AiV2ProcessRequest.class), any(String.class)))
      .willReturn(mockResp);

    // 发送请求
    mockMvc.perform(post("/ai/v2/process")
        .header("X-Device-Id", "kiosk-001")
        .header("Idempotency-Key", "test_key_001")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ok").value(true))
        .andExpect(jsonPath("$.requestId").value("job_123"))
        .andExpect(jsonPath("$.previewUrl").value("http://localhost:8081/files/preview/job_123/preview.png"))
        .andExpect(jsonPath("$.finalUrl").value("http://localhost:8081/files/final/job_123/final.png"))
        .andExpect(jsonPath("$.meta.foo").value("bar"));
  }

  @Test
  void testProcessV2_ValidationError() throws Exception {
    // 构建无效请求（缺少必填字段）
    AiV2ProcessRequest request = new AiV2ProcessRequest();
    // 不设置 sessionId（必填字段）

    // 发送请求，应该返回 400 验证错误
    mockMvc.perform(post("/ai/v2/process")
        .header("X-Device-Id", "kiosk-001")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void testProcessV2_MissingDeviceId() throws Exception {
    // 构建请求
    AiV2ProcessRequest request = new AiV2ProcessRequest();
    request.setSessionId("test_session_001");
    request.setAttemptIndex(0);
    request.setTemplateCode("tpl_001");
    request.setVersionSemver("0.1.0");
    request.setDownloadUrl("http://example.com/template.zip");
    request.setRawPath("D:/path/to/raw/image.jpg");

    // 不提供 X-Device-Id 请求头，应该返回错误（可能是 400 或 500，取决于异常处理）
    // 当前 GlobalExceptionHandler 会返回 500，这是可以接受的
    mockMvc.perform(post("/ai/v2/process")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().is5xxServerError());
  }
}
