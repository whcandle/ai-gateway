package com.mg.aigateway.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public class AiProcessRequest {

  @NotBlank
  private String sessionId;

  @NotNull @Min(0)
  private Integer attemptIndex;

  @NotBlank
  private String templateId;

  @NotBlank
  private String rawPath;

  private Map<String, Object> output;

  private Map<String, Object> options;


  private Map<String, Object> template;


  public String getSessionId() { return sessionId; }
  public void setSessionId(String sessionId) { this.sessionId = sessionId; }

  public Integer getAttemptIndex() { return attemptIndex; }
  public void setAttemptIndex(Integer attemptIndex) { this.attemptIndex = attemptIndex; }

  public String getTemplateId() { return templateId; }
  public void setTemplateId(String templateId) { this.templateId = templateId; }

  public String getRawPath() { return rawPath; }
  public void setRawPath(String rawPath) { this.rawPath = rawPath; }

  public Map<String, Object> getOutput() { return output; }
  public void setOutput(Map<String, Object> output) { this.output = output; }

  public Map<String, Object> getOptions() { return options; }
  public void setOptions(Map<String, Object> options) { this.options = options; }


  public Map<String, Object> getTemplate() { return template; }
  public void setTemplate(Map<String, Object> template) { this.template = template; }
}
