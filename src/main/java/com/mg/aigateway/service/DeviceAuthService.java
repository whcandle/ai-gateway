package com.mg.aigateway.service;

import com.mg.aigateway.config.GatewayConfig;
import org.springframework.stereotype.Service;

@Service
public class DeviceAuthService {
  private final GatewayConfig cfg;

  public DeviceAuthService(GatewayConfig cfg) {
    this.cfg = cfg;
  }

  public boolean allow(String deviceId) {
    if (deviceId == null || deviceId.isBlank()) return false;
    if (cfg.getDeviceAllowList() == null || cfg.getDeviceAllowList().isEmpty()) return true; // 允许全放开（MVP）
    return cfg.getDeviceAllowList().contains(deviceId);
  }
}
