package com.raidlootannouncer;

import com.raidlootannouncer.RewardEvent.Category;
import java.util.*;

final class RewardEventCoordinator {
  interface Output {
    void play(Category category, Runnable started);
  }

  private final Map<String, String> processed =
      new LinkedHashMap<String, String>() {
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
          return size() > 128;
        }
      };
  final SessionStatistics stats = new SessionStatistics();
  private final RaidLootAnnouncerConfig cfg;
  private final Output output;

  RewardEventCoordinator(RaidLootAnnouncerConfig cfg, Output output) {
    this.cfg = cfg;
    this.output = output;
  }

  void preview(Category category) {
    if (cfg.enabled() && !cfg.mute()) output.play(category, () -> {});
  }

  void accept(String local, RewardEvent event) {
    if (!event.confirmed || !event.player.equals(local)) return;
    String key = local + "/" + event.raid;
    if (event.identity.equals(processed.put(key, event.identity))) return;
    if (!cfg.enabled() || !Settings.raid(cfg, event.raid)) return;
    Category c = event.classify(Settings.mega(cfg, event.raid), cfg.additional());
    long ticket = cfg.statistics() ? stats.record(event, c) : -1;
    if (c == Category.ORDINARY
        && (!event.value.isPresent() || event.value.getAsLong() < Math.max(1, cfg.threshold())))
      return;
    if (cfg.mute() || !Settings.alert(cfg, c)) return;
    output.play(c, () -> stats.played(ticket, c));
  }
}
