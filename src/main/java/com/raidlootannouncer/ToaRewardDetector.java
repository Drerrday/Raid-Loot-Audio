package com.raidlootannouncer;

import net.runelite.api.Client;
import net.runelite.api.gameval.*;

final class ToaRewardDetector extends RaidRewardDetector {
  ToaRewardDetector() {
    super(
        Raid.TOA, InterfaceID.TOA_CHESTS, InventoryID.TOA_CHESTS, VarbitID.TOA_CLIENT_PARTYSTATUS);
  }

  @Override
  String mode(Client c) {
    if (!c.getTopLevelWorldView().isInstance()) return "Unknown";
    int level = c.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL);
    return (level >= 300 ? "Expert" : level >= 150 ? "Normal" : "Entry") + " (" + level + ")";
  }
}
