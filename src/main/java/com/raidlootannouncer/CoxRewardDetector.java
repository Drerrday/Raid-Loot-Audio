package com.raidlootannouncer;

import net.runelite.api.Client;
import net.runelite.api.gameval.*;

final class CoxRewardDetector extends RaidRewardDetector {
  CoxRewardDetector() {
    super(
        Raid.COX,
        InterfaceID.RAIDS_REWARDS,
        InventoryID.RAIDS_REWARDS,
        VarbitID.RAIDS_CLIENT_INDUNGEON);
  }

  @Override
  String mode(Client c) {
    return !c.getTopLevelWorldView().isInstance()
        ? "Unknown"
        : c.getVarbitValue(VarbitID.RAIDS_CHALLENGE_MODE) > 0 ? "Challenge" : "Normal";
  }
}
