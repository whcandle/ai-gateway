package com.mg.aigateway.dto;

public class StepInfo {
  private String name;
  private long ms;

  public StepInfo() {}
  public StepInfo(String name, long ms) {
    this.name = name;
    this.ms = ms;
  }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public long getMs() { return ms; }
  public void setMs(long ms) { this.ms = ms; }
}
