package com.mg.aigateway.config;

public class TemplateSpec {
  private String templateId;
  private String name;
  private boolean enabled;

  private Integer outputWidth;
  private Integer outputHeight;

  private String backgroundPath;
  private String overlayPath;

  private SafeArea safeArea;
  private String cropMode; // FIT / FILL

  public static class SafeArea {
    private double x;
    private double y;
    private double w;
    private double h;

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }
    public double getY() { return y; }
    public void setY(double y) { this.y = y; }
    public double getW() { return w; }
    public void setW(double w) { this.w = w; }
    public double getH() { return h; }
    public void setH(double h) { this.h = h; }
  }

  public String getTemplateId() { return templateId; }
  public void setTemplateId(String templateId) { this.templateId = templateId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public boolean isEnabled() { return enabled; }
  public void setEnabled(boolean enabled) { this.enabled = enabled; }

  public Integer getOutputWidth() { return outputWidth; }
  public void setOutputWidth(Integer outputWidth) { this.outputWidth = outputWidth; }

  public Integer getOutputHeight() { return outputHeight; }
  public void setOutputHeight(Integer outputHeight) { this.outputHeight = outputHeight; }

  public String getBackgroundPath() { return backgroundPath; }
  public void setBackgroundPath(String backgroundPath) { this.backgroundPath = backgroundPath; }

  public String getOverlayPath() { return overlayPath; }
  public void setOverlayPath(String overlayPath) { this.overlayPath = overlayPath; }

  public SafeArea getSafeArea() { return safeArea; }
  public void setSafeArea(SafeArea safeArea) { this.safeArea = safeArea; }

  public String getCropMode() { return cropMode; }
  public void setCropMode(String cropMode) { this.cropMode = cropMode; }
}
