package com.mg.aigateway.dto;

import java.util.Map;

public class ErrorBody {
  private String code;
  private String message;
  private Map<String, Object> detail;

  public ErrorBody() {}

  public ErrorBody(String code, String message, Map<String, Object> detail) {
    this.code = code;
    this.message = message;
    this.detail = detail;
  }

  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }

  public String getMessage() { return message; }
  public void setMessage(String message) { this.message = message; }

  public Map<String, Object> getDetail() { return detail; }
  public void setDetail(Map<String, Object> detail) { this.detail = detail; }
}
