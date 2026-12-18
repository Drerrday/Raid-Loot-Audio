package com.raidlootannouncer;

import static org.junit.Assert.*;

import java.util.*;
import net.runelite.api.ChatMessageType;
import org.junit.Test;

public class TeamPurpleTest {
  private final TeamPurple team = new TeamPurple();

  private boolean drop(Raid r, long run, String text) {
    return team.accept(
        r,
        run,
        "Me",
        Set.of("me", "team mate", "bob"),
        text,
        id ->
            Map.of(
                    20997,
                    "Twisted bow",
                    22477,
                    "Avernic defender hilt",
                    25975,
                    "Lightbearer",
                    34717,
                    "Obligator (uncharged)")
                .get(id));
  }

  @Test
  public void optIn() {
    assertEquals(TeamMode.OFF, new RaidLootAnnouncerConfig() {}.teamMode());
  }

  @Test
  public void rejectsPublic() {
    assertFalse(TeamPurple.server(ChatMessageType.PUBLICCHAT));
    assertTrue(TeamPurple.server(ChatMessageType.FRIENDSCHATNOTIFICATION));
  }

  @Test
  public void personalOrOutsider() {
    assertFalse(drop(Raid.COX, 1, "ME - Twisted bow"));
    assertFalse(drop(Raid.COX, 1, "Other - Twisted bow"));
  }

  @Test
  public void duplicateAndNewRun() {
    assertTrue(drop(Raid.COX, 1, "Team\u00a0Mate - Twisted bow"));
    assertFalse(drop(Raid.COX, 1, "team mate - Twisted bow"));
    assertTrue(drop(Raid.COX, 1, "Bob - Twisted bow"));
    assertTrue(drop(Raid.COX, 2, "team mate - Twisted bow"));
  }

  @Test
  public void theatre() {
    assertTrue(drop(Raid.TOB, 1, "Bob found something special: Avernic defender hilt"));
  }

  @Test
  public void tombs() {
    assertFalse(drop(Raid.TOA, 1, "Bob found something special: Tumeken's guardian"));
    assertTrue(drop(Raid.TOA, 1, "Bob found something special: Lightbearer"));
  }

  @Test
  public void archive() {
    assertTrue(drop(Raid.TFA, 1, "Special loot: <col=123456>Bob</col> - Obligator (uncharged)"));
    assertFalse(drop(Raid.TFA, 1, "Bob found something special: Obligator"));
    assertTrue(drop(Raid.TFA, 2, "Special loot: Obligator (Bob)"));
  }
}
