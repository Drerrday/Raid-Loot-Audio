package com.raidlootannouncer;

import net.runelite.api.Client;
import net.runelite.api.gameval.*;

final class TfaRewardDetector extends RaidRewardDetector {
  TfaRewardDetector() {
    super(
        Raid.TFA, InterfaceID.TFA_CHESTS, InventoryID.TFA_CHESTS, VarbitID.TFA_CLIENT_PARTYSTATUS);
  }

  @Override
  boolean eligible(Client c) {
    return c.getVarbitValue(VarbitID.TFA_CLIENT_SPECTATE_MODE) == 0;
  }
}
