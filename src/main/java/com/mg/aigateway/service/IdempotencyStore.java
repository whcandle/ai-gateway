package com.mg.aigateway.service;

import com.mg.aigateway.dto.AiProcessResponse;

import java.util.Optional;

public interface IdempotencyStore {

  /**
   * 如果已有成功结果，直接返回
   */
  Optional<AiProcessResponse> getResult(String key);

  /**
   * 尝试加处理中锁：
   * - 成功：返回 requestId
   * - 失败：说明正在处理中，返回已存在的 requestId
   */
  LockResult tryLock(String key, String requestId, int ttlSeconds);

  void saveResult(String key, AiProcessResponse resp, int ttlSeconds);

  void releaseLock(String key, String requestId);

  record LockResult(boolean acquired, String existingRequestId) {}
}
