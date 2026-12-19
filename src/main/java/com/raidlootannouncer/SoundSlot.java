package com.raidlootannouncer;

import java.util.function.Function;

enum SoundSlot {
  ORDINARY(
      "Ordinary loot",
      "ordinaryPath",
      SoundSelection.ORDINARY,
      RaidLootAnnouncerConfig::ordinaryPath),
  MY_FFA(
      "My purple · FFA", "purplePath", SoundSelection.MY_FFA, RaidLootAnnouncerConfig::purplePath),
  MY_SPLIT(
      "My purple · Split",
      "mySplitPath",
      SoundSelection.SPLIT,
      RaidLootAnnouncerConfig::mySplitPath),
  TEAM_FFA("Teammate · FFA", "ffaPath", SoundSelection.TEAM_FFA, RaidLootAnnouncerConfig::ffaPath),
  TEAM_SPLIT(
      "Teammate · Split", "splitPath", SoundSelection.SPLIT, RaidLootAnnouncerConfig::splitPath),
  MEGA("My mega-rare", "megaPath", SoundSelection.MEGA, RaidLootAnnouncerConfig::megaPath),
  ENTRANCE(
      "Loot room entrance",
      "entrancePath",
      SoundSelection.ENTRANCE,
      RaidLootAnnouncerConfig::entrancePath);
  final String label, key;
  final SoundSelection cue;
  final Function<RaidLootAnnouncerConfig, String> override;

  SoundSlot(
      String label,
      String key,
      SoundSelection cue,
      Function<RaidLootAnnouncerConfig, String> override) {
    this.label = label;
    this.key = key;
    this.cue = cue;
    this.override = override;
  }

  String path(RaidLootAnnouncerConfig cfg) {
    if (this == ENTRANCE) return cfg.entrancePath();
    return SoundPack.resolve(cfg.soundPack(), cue, override.apply(cfg));
  }

  void play(AudioManager audio, RaidLootAnnouncerConfig cfg, Runnable started) {
    if (cfg.enabled() && !cfg.mute()) audio.play(path(cfg), cue, Settings.gain(cfg), started);
  }
}
