package com.mg.aigateway.dto;

import java.util.List;
import java.util.Map;

/**
 * Pipeline V2 响应 DTO。
 * 对应 pipeline 服务的 /pipeline/v2/process JSON 响应。
 * 结构保持宽松以兼容字段扩展。
 */
public class PipelineV2Response {

  private boolean ok;
  private String jobId;
  private TemplateInfo template;
  private Outputs outputs;
  private Map<String, Object> timing;
  private List<String> warnings;
  private List<Map<String, Object>> notes;
  private ErrorBody error;

  public boolean isOk() {
    return ok;
  }

  public void setOk(boolean ok) {
    this.ok = ok;
  }

  public String getJobId() {
    return jobId;
  }

  public void setJobId(String jobId) {
    this.jobId = jobId;
  }

  public TemplateInfo getTemplate() {
    return template;
  }

  public void setTemplate(TemplateInfo template) {
    this.template = template;
  }

  public Outputs getOutputs() {
    return outputs;
  }

  public void setOutputs(Outputs outputs) {
    this.outputs = outputs;
  }

  public Map<String, Object> getTiming() {
    return timing;
  }

  public void setTiming(Map<String, Object> timing) {
    this.timing = timing;
  }

  public List<String> getWarnings() {
    return warnings;
  }

  public void setWarnings(List<String> warnings) {
    this.warnings = warnings;
  }

  public List<Map<String, Object>> getNotes() {
    return notes;
  }

  public void setNotes(List<Map<String, Object>> notes) {
    this.notes = notes;
  }

  public ErrorBody getError() {
    return error;
  }

  public void setError(ErrorBody error) {
    this.error = error;
  }

  // 嵌套类型

  public static class TemplateInfo {
    private String templateCode;
    private String versionSemver;
    private Integer manifestVersion;

    public String getTemplateCode() {
      return templateCode;
    }

    public void setTemplateCode(String templateCode) {
      this.templateCode = templateCode;
    }

    public String getVersionSemver() {
      return versionSemver;
    }

    public void setVersionSemver(String versionSemver) {
      this.versionSemver = versionSemver;
    }

    public Integer getManifestVersion() {
      return manifestVersion;
    }

    public void setManifestVersion(Integer manifestVersion) {
      this.manifestVersion = manifestVersion;
    }
  }

  public static class Outputs {
    private String previewUrl;
    private String finalUrl;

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
  }
}

