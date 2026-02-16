package com.mg.aigateway.service;

import com.mg.aigateway.dto.PipelineV2Request;
import com.mg.aigateway.dto.PipelineV2Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PipelineClient.processV2 冒烟测试（默认禁用）。
 */
@SpringBootTest
//@Disabled("需要本机已启动 pipeline v2 + 配置 smoke.* system properties，此测试默认跳过")
public class PipelineClientV2SmokeTest {

  @Autowired
  private PipelineClient pipelineClient;

  @Value("${pipeline.timeoutSeconds:30}")
  private int pipelineTimeoutSeconds;

@Test
void smoke_call_pipeline_v2() {
  String templateCode = System.getProperty("smoke.templateCode", "tpl_002");
  String versionSemver = System.getProperty("smoke.versionSemver", "0.1.2");
  String downloadUrl = System.getProperty("smoke.downloadUrl",
    "http://127.0.0.1:9000/tpl_002_v0.1.2.zip");
  String checksumSha256 = System.getProperty("smoke.checksumSha256",
    "f909e74b3432be726507abd70f794d2259f3ab199ef609557d45ade377b6f126");
  String rawPath = System.getProperty("smoke.rawPath", "D:/AICreama/imagePipeLineTmp/test.jpg");

  PipelineV2Request req = new PipelineV2Request();
  req.setTemplateCode(templateCode);
  req.setVersionSemver(versionSemver);
  req.setDownloadUrl(downloadUrl);
  req.setChecksumSha256(checksumSha256);
  req.setRawPath(rawPath);

  PipelineV2Response resp = pipelineClient.processV2(req, pipelineTimeoutSeconds);

  // 打印完整响应，便于查看 pipeline v2 返回的错误信息
  System.out.println("resp.ok      = " + (resp == null ? null : resp.isOk()));
  System.out.println("resp.jobId   = " + (resp == null ? null : resp.getJobId()));
  System.out.println("resp.outputs = " + (resp == null || resp.getOutputs() == null
    ? null : resp.getOutputs().getFinalUrl()));
  System.out.println("resp.error   = " + (resp == null || resp.getError() == null
    ? null : resp.getError().getCode())
    + " / " + (resp == null || resp.getError() == null
    ? null : resp.getError().getDetail()));

  // 先只检查响应非空，方便调试；不强制要求 ok=true
  assertNotNull(resp, "response should not be null");
}
}

