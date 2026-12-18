package com.raidlootannouncer;

import java.util.*;
import java.util.function.IntToLongFunction;

final class LootValuationService {
  // ItemManager reads cached GE data and client definitions. Never call it on a worker.
  static OptionalLong total(Map<Integer, Long> items, IntToLongFunction ge) {
    long sum = 0;
    try {
      for (Map.Entry<Integer, Long> e : items.entrySet()) {
        long price = ge.applyAsLong(e.getKey());
        if (price <= 0 || e.getValue() <= 0) return OptionalLong.empty();
        sum = Math.addExact(sum, Math.multiplyExact(price, e.getValue()));
      }
      return items.isEmpty() ? OptionalLong.empty() : OptionalLong.of(sum);
    } catch (RuntimeException unavailable) {
      return OptionalLong.empty();
    }
  }
}
