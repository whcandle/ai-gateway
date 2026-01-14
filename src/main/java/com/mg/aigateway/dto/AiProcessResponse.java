package com.mg.aigateway.dto;

import java.util.Map;

public class AiProcessResponse {
  private boolean ok;
  private String requestId;
  private String previewUrl;
  private String finalUrl;
  private Map<String, Object> meta;
  private ErrorBody error;

  public static AiProcessResponse ok(String requestId, String previewUrl, String finalUrl, Map<String, Object> meta) {
    AiProcessResponse r = new AiProcessResponse();
    r.ok = true;
    r.requestId = requestId;
    r.previewUrl = previewUrl;
    r.finalUrl = finalUrl;
    r.meta = meta;
    return r;
  }

  public static AiProcessResponse fail(String code, String message, Map<String, Object> detail) {
    AiProcessResponse r = new AiProcessResponse();
    r.ok = false;
    r.error = new ErrorBody(code, message, detail);
    return r;
  }

  public boolean isOk() { return ok; }
  public void setOk(boolean ok) { this.ok = ok; }

  public String getRequestId() { return requestId; }
  public void setRequestId(String requestId) { this.requestId = requestId; }

  public String getPreviewUrl() { return previewUrl; }
  public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }

  public String getFinalUrl() { return finalUrl; }
  public void setFinalUrl(String finalUrl) { this.finalUrl = finalUrl; }

  public Map<String, Object> getMeta() { return meta; }
  public void setMeta(Map<String, Object> meta) { this.meta = meta; }

  public ErrorBody getError() { return error; }
  public void setError(ErrorBody error) { this.error = error; }
}
