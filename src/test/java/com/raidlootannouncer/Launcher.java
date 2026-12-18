package com.raidlootannouncer;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class Launcher {
  @SuppressWarnings("unchecked")
  public static void main(String[] args) throws Exception {
    ExternalPluginManager.loadBuiltin(RaidLootAnnouncerPlugin.class);
    RuneLite.main(args);
  }
}
