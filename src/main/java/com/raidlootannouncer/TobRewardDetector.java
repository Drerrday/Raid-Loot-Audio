package com.raidlootannouncer;

import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.*;

final class TobRewardDetector extends RaidRewardDetector {
  TobRewardDetector() {
    super(
        Raid.TOB, InterfaceID.TOB_CHESTS, InventoryID.TOB_CHESTS, VarbitID.TOB_CLIENT_PARTYSTATUS);
  }

  @Override
  boolean eligible(Client c) {
    int region =
        WorldPoint.fromLocalInstance(c, c.getLocalPlayer().getLocalLocation()).getRegionID();
    return region == 12867 || region == 14642;
  }
}
