package com.mg.aigateway.dto;

import java.util.Map;

/**
 * Pipeline V2 请求 DTO。
 * 对应 pipeline 服务的 /pipeline/v2/process JSON 请求体（JSON + rawPath）。
 */
public class PipelineV2Request {

  private String templateCode;
  private String versionSemver;
  private String downloadUrl;
  private String checksumSha256;
  private String rawPath;
  private Map<String, Object> options;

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

  public String getDownloadUrl() {
    return downloadUrl;
  }

  public void setDownloadUrl(String downloadUrl) {
    this.downloadUrl = downloadUrl;
  }

  public String getChecksumSha256() {
    return checksumSha256;
  }

  public void setChecksumSha256(String checksumSha256) {
    this.checksumSha256 = checksumSha256;
  }

  public String getRawPath() {
    return rawPath;
  }

  public void setRawPath(String rawPath) {
    this.rawPath = rawPath;
  }

  public Map<String, Object> getOptions() {
    return options;
  }

  public void setOptions(Map<String, Object> options) {
    this.options = options;
  }
}

