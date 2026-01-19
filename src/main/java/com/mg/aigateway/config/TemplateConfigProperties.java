package com.mg.aigateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "templates")
public class TemplateConfigProperties {
  private List<TemplateSpec> items = new ArrayList<>();

  public List<TemplateSpec> getItems() { return items; }
  public void setItems(List<TemplateSpec> items) { this.items = items; }
}
