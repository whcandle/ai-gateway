package com.mg.aigateway.service;

import com.mg.aigateway.dto.AiProcessResponse;
import com.mg.aigateway.dto.AiV2ProcessResponse;

import java.util.Optional;

/**
 * 幂等存储接口。
 *
 * v1/v2 公用同一套锁与缓存机制，但结果类型不同：
 * - v1: AiProcessResponse
 * - v2: AiV2ProcessResponse
 *
 * 为避免破坏既有 v1 行为，保留原有方法，并为 v2 增加独立的结果读写接口。
 */
public interface IdempotencyStore {

  /**
   * 如果已有 v1 成功结果，直接返回。
   */
  Optional<AiProcessResponse> getResult(String key);

  /**
   * 如果已有 v2 成功结果，直接返回。
   */
  Optional<AiV2ProcessResponse> getResultV2(String key);

  /**
   * 尝试加处理中锁：
   * - 成功：返回 requestId
   * - 失败：说明正在处理中，返回已存在的 requestId
   */
  LockResult tryLock(String key, String requestId, int ttlSeconds);

  /**
   * 保存 v1 成功结果。
   */
  void saveResult(String key, AiProcessResponse resp, int ttlSeconds);

  /**
   * 保存 v2 成功结果。
   */
  void saveResultV2(String key, AiV2ProcessResponse resp, int ttlSeconds);

  void releaseLock(String key, String requestId);

  record LockResult(boolean acquired, String existingRequestId) {}
}
