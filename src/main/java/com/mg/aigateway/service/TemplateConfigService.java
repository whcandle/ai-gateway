package com.mg.aigateway.service;

import com.mg.aigateway.config.TemplateConfigProperties;
import com.mg.aigateway.config.TemplateSpec;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TemplateConfigService {
  private final TemplateConfigProperties props;

  public TemplateConfigService(TemplateConfigProperties props) {
    this.props = props;
  }

  public Optional<TemplateSpec> findEnabled(String templateId) {
    return props.getItems().stream()
      .filter(t -> t.isEnabled() && t.getTemplateId().equals(templateId))
      .findFirst();
  }
}
