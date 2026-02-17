package com.mg.aigateway.service;

import com.mg.aigateway.dto.AiProcessResponse;
import com.mg.aigateway.dto.AiV2ProcessResponse;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InMemoryIdempotencyStore implements IdempotencyStore {

  private static class LockRec {
    String requestId;
    Instant expireAt;
  }

  private static class ResultRecV1 {
    AiProcessResponse resp;
    Instant expireAt;
  }

  private static class ResultRecV2 {
    AiV2ProcessResponse resp;
    Instant expireAt;
  }

  private final Map<String, LockRec> locks = new ConcurrentHashMap<>();
  private final Map<String, ResultRecV1> resultsV1 = new ConcurrentHashMap<>();
  private final Map<String, ResultRecV2> resultsV2 = new ConcurrentHashMap<>();

  @Override
  public Optional<AiProcessResponse> getResult(String key) {
    ResultRecV1 rec = resultsV1.get(key);
    if (rec == null) return Optional.empty();
    if (rec.expireAt.isBefore(Instant.now())) {
      resultsV1.remove(key);
      return Optional.empty();
    }
    return Optional.of(rec.resp);
  }

  @Override
  public Optional<AiV2ProcessResponse> getResultV2(String key) {
    ResultRecV2 rec = resultsV2.get(key);
    if (rec == null) return Optional.empty();
    if (rec.expireAt.isBefore(Instant.now())) {
      resultsV2.remove(key);
      return Optional.empty();
    }
    return Optional.of(rec.resp);
  }

  @Override
  public LockResult tryLock(String key, String requestId, int ttlSeconds) {
    cleanupExpiredLocks();
    LockRec existing = locks.get(key);
    if (existing != null && existing.expireAt.isAfter(Instant.now())) {
      return new LockResult(false, existing.requestId);
    }
    LockRec rec = new LockRec();
    rec.requestId = requestId;
    rec.expireAt = Instant.now().plusSeconds(ttlSeconds);
    locks.put(key, rec);
    return new LockResult(true, null);
  }

  @Override
  public void saveResult(String key, AiProcessResponse resp, int ttlSeconds) {
    ResultRecV1 rec = new ResultRecV1();
    rec.resp = resp;
    rec.expireAt = Instant.now().plusSeconds(ttlSeconds);
    resultsV1.put(key, rec);
  }

  @Override
  public void saveResultV2(String key, AiV2ProcessResponse resp, int ttlSeconds) {
    ResultRecV2 rec = new ResultRecV2();
    rec.resp = resp;
    rec.expireAt = Instant.now().plusSeconds(ttlSeconds);
    resultsV2.put(key, rec);
  }

  @Override
  public void releaseLock(String key, String requestId) {
    LockRec rec = locks.get(key);
    if (rec == null) return;
    // 只允许持锁者释放
    if (rec.requestId != null && rec.requestId.equals(requestId)) {
      locks.remove(key);
    }
  }

  private void cleanupExpiredLocks() {
    Instant now = Instant.now();
    locks.entrySet().removeIf(e -> e.getValue().expireAt.isBefore(now));
  }
}
