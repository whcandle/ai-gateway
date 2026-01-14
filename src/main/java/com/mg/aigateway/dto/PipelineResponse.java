package com.mg.aigateway.dto;

import java.util.List;

public class PipelineResponse {
  private boolean ok;
  private String previewUrl;
  private String finalUrl;
  private List<StepInfo> steps;
  private ErrorBody error;

  public boolean isOk() { return ok; }
  public void setOk(boolean ok) { this.ok = ok; }

  public String getPreviewUrl() { return previewUrl; }
  public void setPreviewUrl(String previewUrl) { this.previewUrl = previewUrl; }

  public String getFinalUrl() { return finalUrl; }
  public void setFinalUrl(String finalUrl) { this.finalUrl = finalUrl; }

  public List<StepInfo> getSteps() { return steps; }
  public void setSteps(List<StepInfo> steps) { this.steps = steps; }

  public ErrorBody getError() { return error; }
  public void setError(ErrorBody error) { this.error = error; }
}
