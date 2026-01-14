package com.mg.aigateway.dto;

import java.util.Map;

public class PipelineRequest {
  private String requestId;
  private String sessionId;
  private Integer attemptIndex;
  private String rawPath;
  private Map<String, Object> template;
  private Map<String, Object> options;
  private Map<String, Object> output;

  public String getRequestId() { return requestId; }
  public void setRequestId(String requestId) { this.requestId = requestId; }

  public String getSessionId() { return sessionId; }
  public void setSessionId(String sessionId) { this.sessionId = sessionId; }

  public Integer getAttemptIndex() { return attemptIndex; }
  public void setAttemptIndex(Integer attemptIndex) { this.attemptIndex = attemptIndex; }

  public String getRawPath() { return rawPath; }
  public void setRawPath(String rawPath) { this.rawPath = rawPath; }

  public Map<String, Object> getTemplate() { return template; }
  public void setTemplate(Map<String, Object> template) { this.template = template; }

  public Map<String, Object> getOptions() { return options; }
  public void setOptions(Map<String, Object> options) { this.options = options; }

  public Map<String, Object> getOutput() { return output; }
  public void setOutput(Map<String, Object> output) { this.output = output; }
}
