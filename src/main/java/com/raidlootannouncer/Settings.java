package com.raidlootannouncer;

import com.raidlootannouncer.RewardEvent.Category;

final class Settings {
  static boolean raid(RaidLootAnnouncerConfig cfg, Raid key) {
    switch (key) {
      case COX:
        return cfg.cox();
      case TOB:
        return cfg.tob();
      case TOA:
        return cfg.toa();
      case TFA:
        return cfg.tfa();
      default:
        throw new AssertionError(key);
    }
  }

  static boolean mega(RaidLootAnnouncerConfig cfg, Raid key) {
    switch (key) {
      case COX:
        return cfg.coxMega();
      case TOB:
        return cfg.tobMega();
      case TOA:
        return cfg.toaMega();
      case TFA:
        return cfg.tfaMega();
      default:
        throw new AssertionError(key);
    }
  }

  static boolean alert(RaidLootAnnouncerConfig cfg, Category key) {
    switch (key) {
      case ORDINARY:
        return cfg.ordinary();
      case PURPLE:
        return cfg.purple();
      case MEGA:
        return cfg.mega();
      default:
        throw new AssertionError(key);
    }
  }

  static double gain(RaidLootAnnouncerConfig cfg) {
    return Math.max(0, Math.min(100, cfg.volume())) / 100.0;
  }

  static SoundSlot personal(RaidLootAnnouncerConfig cfg, Category key) {
    switch (key) {
      case ORDINARY:
        return SoundSlot.ORDINARY;
      case PURPLE:
        return cfg.teamMode() == TeamMode.SPLIT ? SoundSlot.MY_SPLIT : SoundSlot.MY_FFA;
      case MEGA:
        return SoundSlot.MEGA;
      default:
        throw new AssertionError(key);
    }
  }
}
