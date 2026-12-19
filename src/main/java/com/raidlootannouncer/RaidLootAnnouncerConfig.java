package com.raidlootannouncer;

import net.runelite.client.config.*;

@ConfigGroup("raidlootannouncer")
public interface RaidLootAnnouncerConfig extends Config {
  @ConfigItem(
      keyName = SoundPack.KEY,
      name = "Sound pack",
      description = "Imported local WAV files",
      hidden = true)
  default String soundPack() {
    return "";
  }

  @ConfigSection(name = "General", description = "General", position = 0)
  String generalSection = "general";

  @ConfigItem(
      keyName = "teamMode",
      name = "Loot mode",
      description =
          "Controls both purple sounds. Off silences teammates and uses FFA for your purple.",
      section = generalSection,
      position = 0)
  default TeamMode teamMode() {
    return TeamMode.OFF;
  }

  @ConfigItem(
      keyName = "enabled",
      name = "Enable Raid Loot Announcer",
      description = "Enable Raid Loot Announcer",
      section = generalSection,
      position = 1)
  default boolean enabled() {
    return true;
  }

  @ConfigItem(
      keyName = "mute",
      name = "Master mute",
      description = "Master mute",
      section = generalSection,
      position = 2)
  default boolean mute() {
    return false;
  }

  @Units(Units.PERCENT)
  @Range(min = 0, max = 100)
  @ConfigItem(
      keyName = "volume",
      name = "Master volume",
      description = "Master volume",
      section = generalSection,
      position = 3)
  default int volume() {
    return 100;
  }

  @ConfigItem(
      keyName = "statistics",
      name = "Session statistics",
      description = "Session statistics",
      section = generalSection,
      position = 4)
  default boolean statistics() {
    return true;
  }

  @ConfigItem(
      keyName = "debug",
      name = "Debug logging",
      description = "Debug logging",
      section = generalSection,
      position = 5)
  default boolean debug() {
    return false;
  }

  @ConfigSection(name = "Raids", description = "Raids", position = 6)
  String raidsSection = "raids";

  @ConfigItem(
      keyName = "cox",
      name = "Chambers of Xeric",
      description = "Chambers of Xeric",
      section = raidsSection,
      position = 7)
  default boolean cox() {
    return true;
  }

  @ConfigItem(
      keyName = "tob",
      name = "Theatre of Blood",
      description = "Theatre of Blood",
      section = raidsSection,
      position = 8)
  default boolean tob() {
    return true;
  }

  @ConfigItem(
      keyName = "toa",
      name = "Tombs of Amascut",
      description = "Tombs of Amascut",
      section = raidsSection,
      position = 9)
  default boolean toa() {
    return true;
  }

  @ConfigItem(
      keyName = "tfa",
      name = "The Fractured Archive",
      description = "The Fractured Archive",
      section = raidsSection,
      position = 10)
  default boolean tfa() {
    return true;
  }

  @ConfigSection(
      name = "Personal alerts",
      description = "Choose which rewards play sounds",
      position = 11)
  String alertsSection = "alerts";

  @ConfigItem(
      keyName = "ordinary",
      name = "Ordinary loot",
      description = "Play a sound for ordinary loot rewards",
      section = alertsSection,
      position = 12)
  default boolean ordinary() {
    return true;
  }

  @Range(min = 1, max = 2147483647)
  @ConfigItem(
      keyName = "threshold",
      name = "Ordinary minimum GP",
      description = "Inclusive GE value",
      section = alertsSection,
      position = 13)
  default int threshold() {
    return 1000000;
  }

  @ConfigItem(
      keyName = "purple",
      name = "My purple",
      description = "Play a sound for my purple rewards",
      section = alertsSection,
      position = 14)
  default boolean purple() {
    return true;
  }

  @ConfigItem(
      keyName = "mega",
      name = "Mega-rare",
      description = "Play a sound for mega-rare rewards",
      section = alertsSection,
      position = 15)
  default boolean mega() {
    return true;
  }

  @ConfigSection(name = "Mega-rare items", description = "Mega-rare items", position = 30)
  String itemsSection = "items";

  @ConfigItem(
      keyName = "coxMega",
      name = "Twisted bow",
      description = "Twisted bow",
      section = itemsSection,
      position = 31)
  default boolean coxMega() {
    return true;
  }

  @ConfigItem(
      keyName = "tobMega",
      name = "Scythe of vitur",
      description = "Scythe of vitur",
      section = itemsSection,
      position = 32)
  default boolean tobMega() {
    return true;
  }

  @ConfigItem(
      keyName = "toaMega",
      name = "Tumeken’s shadow",
      description = "Tumeken’s shadow",
      section = itemsSection,
      position = 33)
  default boolean toaMega() {
    return true;
  }

  @ConfigItem(
      keyName = "tfaMega",
      name = "Obligator",
      description = "Obligator",
      section = itemsSection,
      position = 34)
  default boolean tfaMega() {
    return true;
  }

  @ConfigItem(
      keyName = "additional",
      name = "Extra item IDs",
      description = "Comma-separated unnoted item IDs",
      section = itemsSection,
      position = 35)
  default String additional() {
    return "";
  }

  // Stored by the sidebar. Keep these keys stable across upgrades.
  @ConfigItem(
      keyName = "ordinaryPath",
      name = "Custom WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String ordinaryPath() {
    return "";
  }

  @ConfigItem(
      keyName = "mySplitPath",
      name = "My Split WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String mySplitPath() {
    return "";
  }

  @ConfigItem(
      keyName = "purplePath",
      name = "My FFA WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String purplePath() {
    return "";
  }

  @ConfigItem(
      keyName = "megaPath",
      name = "Custom WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String megaPath() {
    return "";
  }

  @ConfigItem(
      keyName = "ffaPath",
      name = "FFA negative WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String ffaPath() {
    return "";
  }

  @ConfigItem(
      keyName = "splitPath",
      name = "Split positive WAV",
      description = "Selected in Customize sounds",
      hidden = true)
  default String splitPath() {
    return "";
  }

  @ConfigItem(
      keyName = "entrance",
      name = "Loot room entrance",
      description = "Play once on entering the vault, or on raid completion after Olm",
      section = generalSection,
      position = 6)
  default boolean entrance() {
    return true;
  }

  @ConfigItem(
      keyName = "entrancePath",
      name = "Entrance WAV",
      description = "Imported entrance sound",
      hidden = true)
  default String entrancePath() {
    return "";
  }
}
