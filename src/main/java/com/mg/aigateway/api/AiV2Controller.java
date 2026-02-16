package com.mg.aigateway.api;

import com.mg.aigateway.dto.AiV2ProcessRequest;
import com.mg.aigateway.dto.AiV2ProcessResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * V2 API Controller
 * 
 * 提供 /ai/v2/process 接口
 * 当前实现为占位实现，返回假数据，不调用 pipeline 服务
 */
@RestController
@RequestMapping("/ai/v2")
public class AiV2Controller {

  /**
   * V2 处理接口（占位实现）
   * 
   * 当前返回固定的成功响应，不调用任何 service
   * 
   * @param deviceId 设备 ID（请求头）
   * @param idempotencyKey 幂等性键（请求头，可选）
   * @param req 处理请求
   * @return 处理响应（占位数据）
   */
  @PostMapping("/process")
  public AiV2ProcessResponse process(
    @RequestHeader(name = "X-Device-Id") String deviceId,
    @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
    @Valid @RequestBody AiV2ProcessRequest req
  ) {
    // 构建 meta 信息
    Map<String, Object> meta = new HashMap<>();
    
    // notes 包含 V2_STUB
    Map<String, Object> note = new HashMap<>();
    note.put("code", "V2_STUB");
    note.put("message", "This is a stub response. V2 implementation is in progress.");
    note.put("details", Map.of("version", "v2", "status", "stub"));
    
    meta.put("notes", List.of(note));
    meta.put("timing", Map.of("totalMs", 0));
    meta.put("template", Map.of(
      "templateCode", req.getTemplateCode(),
      "versionSemver", req.getVersionSemver()
    ));
    
    // 返回占位响应
    return AiV2ProcessResponse.ok(
      "debug",  // requestId
      "http://localhost:9002/files/preview/debug/preview.png",  // previewUrl 占位
      "http://localhost:9002/files/final/debug/final.png",     // finalUrl 占位
      meta
    );
  }
}
