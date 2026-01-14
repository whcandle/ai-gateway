package com.mg.aigateway.service;

import com.mg.aigateway.dto.AiProcessResponse;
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

  private static class ResultRec {
    AiProcessResponse resp;
    Instant expireAt;
  }

  private final Map<String, LockRec> locks = new ConcurrentHashMap<>();
  private final Map<String, ResultRec> results = new ConcurrentHashMap<>();

  @Override
  public Optional<AiProcessResponse> getResult(String key) {
    ResultRec rec = results.get(key);
    if (rec == null) return Optional.empty();
    if (rec.expireAt.isBefore(Instant.now())) {
      results.remove(key);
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
    ResultRec rec = new ResultRec();
    rec.resp = resp;
    rec.expireAt = Instant.now().plusSeconds(ttlSeconds);
    results.put(key, rec);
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
