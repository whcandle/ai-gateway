package com.mg.aigateway.service;

import java.util.concurrent.Semaphore;

public class ConcurrencyGate {
  private final Semaphore sem;

  public ConcurrencyGate(int maxConcurrent) {
    this.sem = new Semaphore(maxConcurrent);
  }

  public boolean tryEnter() {
    return sem.tryAcquire();
  }

  public void exit() {
    sem.release();
  }
}
