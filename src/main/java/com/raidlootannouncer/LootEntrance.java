package com.raidlootannouncer;

import net.runelite.api.ChatMessageType;
import net.runelite.client.util.Text;

// Require a final encounter before its vault. Login inside a vault is not an entrance.
final class LootEntrance {
  private Raid armed;
  private boolean played;

  void reset() {
    armed = null;
    played = false;
  }

  Raid region(int id, boolean spectatingTfa) {
    if (played) return null;
    switch (id) {
      case 12611:
        armed = Raid.TOB;
        break; // Verzik
      case 15184:
      case 15696:
        armed = Raid.TOA;
        break; // Wardens
      case 16472:
        armed = spectatingTfa ? null : Raid.TFA;
        break;
      case 12867:
        return enter(Raid.TOB);
      case 14672:
        return enter(Raid.TOA);
      case 16474:
        if (!spectatingTfa) return enter(Raid.TFA);
        break;
    }
    return null;
  }

  private Raid enter(Raid raid) {
    if (armed != raid) return null;
    played = true;
    return raid;
  }

  boolean chambers(ChatMessageType type, String message) {
    if (played
        || !TeamPurple.server(type)
        || message == null
        || !Text.removeTags(message).startsWith("Congratulations - your raid is complete!"))
      return false;
    played = true;
    return true;
  }
}
