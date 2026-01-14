package com.mg.aigateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "gateway")
public class GatewayConfig {
  private int maxConcurrent = 2;
  private int idempotencyLockTtlSeconds = 120;
  private int idempotencyResultTtlSeconds = 3600;
  private List<String> deviceAllowList = List.of();

  public int getMaxConcurrent() { return maxConcurrent; }
  public void setMaxConcurrent(int maxConcurrent) { this.maxConcurrent = maxConcurrent; }

  public int getIdempotencyLockTtlSeconds() { return idempotencyLockTtlSeconds; }
  public void setIdempotencyLockTtlSeconds(int v) { this.idempotencyLockTtlSeconds = v; }

  public int getIdempotencyResultTtlSeconds() { return idempotencyResultTtlSeconds; }
  public void setIdempotencyResultTtlSeconds(int v) { this.idempotencyResultTtlSeconds = v; }

  public List<String> getDeviceAllowList() { return deviceAllowList; }
  public void setDeviceAllowList(List<String> deviceAllowList) { this.deviceAllowList = deviceAllowList; }
}
