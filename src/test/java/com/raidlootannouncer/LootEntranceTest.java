package com.raidlootannouncer;

import static org.junit.Assert.*;

import net.runelite.api.ChatMessageType;
import org.junit.Test;

public class LootEntranceTest {
  @Test
  public void oncePerVaultAndNoLoginReplay() {
    check(12611, 12867, Raid.TOB);
    check(15184, 14672, Raid.TOA);
    check(15696, 14672, Raid.TOA);
    check(16472, 16474, Raid.TFA);
  }

  private void check(int boss, int vault, Raid raid) {
    LootEntrance e = new LootEntrance();
    assertNull(e.region(vault, false));
    assertNull(e.region(boss, false));
    assertNull(e.region(14642, false));
    assertEquals(raid, e.region(vault, false));
    assertNull(e.region(vault, false));
    e.region(boss, false);
    assertNull(e.region(vault, false));
    e.reset();
    assertNull(e.region(vault, false));
    e.region(boss, false);
    assertEquals(raid, e.region(vault, false));
  }

  @Test
  public void spectatorAndWrongVault() {
    LootEntrance e = new LootEntrance();
    e.region(16472, true);
    assertNull(e.region(16474, true));
    e.region(12611, false);
    assertNull(e.region(14672, false));
  }

  @Test
  public void olmRequiresServerCompletion() {
    LootEntrance e = new LootEntrance();
    String line = "<col=ff0000>Congratulations - your raid is complete!</col> Team size: Solo";
    assertFalse(e.chambers(ChatMessageType.PUBLICCHAT, line));
    assertFalse(e.chambers(ChatMessageType.GAMEMESSAGE, "Your loot"));
    assertTrue(e.chambers(ChatMessageType.FRIENDSCHATNOTIFICATION, line));
    assertFalse(e.chambers(ChatMessageType.GAMEMESSAGE, line));
  }

  @Test
  public void existingPacksStayCompatible() {
    assertEquals(5, SoundSelection.PACK.size());
    assertFalse(SoundSelection.PACK.contains(SoundSelection.ENTRANCE));
    assertTrue(new RaidLootAnnouncerConfig() {}.entrance());
  }
}
