package com.raidlootannouncer;

import java.util.*;

// Client-thread state. A lobby exit does not expire the last claim.
final class ClaimWindow {
  private final Map<String, Long> runs = new HashMap<>();
  private final Set<Raid> entered = EnumSet.noneOf(Raid.class);
  private boolean armed;
  private RaidRewardDetector pending;
  private int attempts;
  private RewardEvent candidate;

  void observe(String player, boolean instance, Collection<Raid> active) {
    if (!instance) {
      armed = true;
      entered.clear();
      return;
    }
    if (armed)
      for (Raid raid : active)
        if (entered.add(raid)) runs.merge(player + "/" + raid, 1L, Long::sum);
  }

  long run(String player, Raid raid) {
    return runs.getOrDefault(player + "/" + raid, 0L);
  }

  void open(RaidRewardDetector detector) {
    candidate = null;
    pending = detector;
    attempts = 3;
  }

  RaidRewardDetector pending() {
    return pending;
  }

  // Require the full claim inventory to agree across consecutive server ticks.
  boolean stable(RewardEvent next) {
    RewardEvent previous = candidate;
    candidate = next;
    if (previous == null || next == null || !previous.identity.equals(next.identity)) return false;
    return previous.items.equals(next.items);
  }

  void tick() {
    if (pending != null && --attempts <= 0) close();
  }

  void close() {
    candidate = null;
    pending = null;
  }

  void logout() {
    close();
    armed = false;
    entered.clear();
  }
}
