package com.mg.aigateway.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * V2 处理请求 DTO
 * 
 * 包含：
 * - sessionId: 会话 ID
 * - attemptIndex: 尝试次数索引
 * - templateCode: 模板代码
 * - versionSemver: 模板版本号（语义化版本）
 * - downloadUrl: 模板下载地址
 * - checksumSha256: 模板 SHA256 校验和（可选）
 * - rawPath: 原始图像路径（服务器本地路径）
 */
public class AiV2ProcessRequest {

  @NotBlank
  private String sessionId;

  @NotNull
  @Min(0)
  private Integer attemptIndex;

  @NotBlank
  private String templateCode;

  @NotBlank
  private String versionSemver;

  @NotBlank
  private String downloadUrl;

  private String checksumSha256;

  @NotBlank
  private String rawPath;

  // Getters and Setters
  public String getSessionId() {
    return sessionId;
  }

  public void setSessionId(String sessionId) {
    this.sessionId = sessionId;
  }

  public Integer getAttemptIndex() {
    return attemptIndex;
  }

  public void setAttemptIndex(Integer attemptIndex) {
    this.attemptIndex = attemptIndex;
  }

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
}
