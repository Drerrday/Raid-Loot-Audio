package com.raidlootannouncer;

import java.util.*;

final class RewardEvent {
  enum Category {
    ORDINARY,
    PURPLE,
    MEGA
  }

  final Raid raid;
  final String player, mode, source, identity;
  final int tick;
  final Map<Integer, Long> items;
  final Set<Integer> uniques;
  final OptionalLong value;
  final boolean confirmed;

  RewardEvent(
      Raid raid,
      String player,
      String mode,
      String source,
      long run,
      int tick,
      Map<Integer, Long> items,
      OptionalLong value,
      boolean personal) {
    this.raid = raid;
    this.player = player;
    this.mode = mode;
    this.source = source;
    this.tick = tick;
    this.items = Map.copyOf(items);
    this.value = value;
    identity = player + "/" + raid + "/" + run;
    Set<Integer> hits = new HashSet<>(items.keySet());
    hits.retainAll(raid.uniques);
    uniques = Set.copyOf(hits);
    confirmed =
        personal
            && !player.isBlank()
            && !items.isEmpty()
            && items.entrySet().stream().allMatch(e -> e.getKey() > 0 && e.getValue() > 0);
  }

  Category classify(boolean defaultMega, String extra) {
    if (defaultMega && items.containsKey(raid.mega)) return Category.MEGA;
    for (String token : extra.split("[,\\s]+")) {
      try {
        if (items.containsKey(Raid.base(Integer.parseInt(token)))) return Category.MEGA;
      } catch (NumberFormatException ignored) {
        /* Ignore malformed list entries. */
      }
    }
    return uniques.isEmpty() ? Category.ORDINARY : Category.PURPLE;
  }
}
