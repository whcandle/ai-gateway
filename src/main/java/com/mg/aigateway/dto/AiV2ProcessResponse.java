package com.mg.aigateway.dto;

import java.util.Map;

/**
 * V2 处理响应 DTO
 * 
 * 包含：
 * - ok: 处理是否成功
 * - requestId: 请求 ID
 * - previewUrl: 预览图 URL
 * - finalUrl: 最终图 URL
 * - meta: 元数据（包含 notes/timing/template 等信息）
 * - error: 错误信息（如果 ok=false）
 */
public class AiV2ProcessResponse {

  private boolean ok;
  private String requestId;
  private String previewUrl;
  private String finalUrl;
  private Map<String, Object> meta;
  private ErrorBody error;

  /**
   * 创建成功响应
   * 
   * @param requestId 请求 ID
   * @param previewUrl 预览图 URL
   * @param finalUrl 最终图 URL
   * @param meta 元数据（包含 notes/timing/template 等信息）
   * @return 成功响应对象
   */
  public static AiV2ProcessResponse ok(String requestId, String previewUrl, String finalUrl, Map<String, Object> meta) {
    AiV2ProcessResponse r = new AiV2ProcessResponse();
    r.ok = true;
    r.requestId = requestId;
    r.previewUrl = previewUrl;
    r.finalUrl = finalUrl;
    r.meta = meta;
    return r;
  }

  /**
   * 创建失败响应
   * 
   * @param code 错误代码
   * @param message 错误消息
   * @param detail 错误详情
   * @return 失败响应对象
   */
  public static AiV2ProcessResponse fail(String code, String message, Map<String, Object> detail) {
    AiV2ProcessResponse r = new AiV2ProcessResponse();
    r.ok = false;
    r.error = new ErrorBody(code, message, detail);
    return r;
  }

  // Getters and Setters
  public boolean isOk() {
    return ok;
  }

  public void setOk(boolean ok) {
    this.ok = ok;
  }

  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(String requestId) {
    this.requestId = requestId;
  }

  public String getPreviewUrl() {
    return previewUrl;
  }

  public void setPreviewUrl(String previewUrl) {
    this.previewUrl = previewUrl;
  }

  public String getFinalUrl() {
    return finalUrl;
  }

  public void setFinalUrl(String finalUrl) {
    this.finalUrl = finalUrl;
  }

  public Map<String, Object> getMeta() {
    return meta;
  }

  public void setMeta(Map<String, Object> meta) {
    this.meta = meta;
  }

  public ErrorBody getError() {
    return error;
  }

  public void setError(ErrorBody error) {
    this.error = error;
  }
}
