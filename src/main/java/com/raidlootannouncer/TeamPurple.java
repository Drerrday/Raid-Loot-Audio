package com.raidlootannouncer;

import java.util.*;
import java.util.function.IntFunction;
import net.runelite.api.*;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.VarClientID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.Text;

final class TeamPurple {
  private final Map<String, Long> seen = new HashMap<>();

  private static String clean(String text) {
    return text == null
        ? ""
        : Text.removeTags(text)
            .replace('\u00a0', ' ')
            .replace('_', ' ')
            .trim()
            .toLowerCase(Locale.ROOT);
  }

  static boolean server(ChatMessageType type) {
    return type == ChatMessageType.FRIENDSCHATNOTIFICATION
        || type == ChatMessageType.GAMEMESSAGE
        || type == ChatMessageType.SPAM;
  }

  static Set<String> party(Client client, Raid raid) {
    Set<String> roster = new HashSet<>();
    if (raid == Raid.COX) {
      for (Player p : client.getTopLevelWorldView().players()) roster.add(clean(p.getName()));
    } else {
      int first =
          raid == Raid.TOB
              ? VarClientID.TOB_CLIENT_NAME0
              : raid == Raid.TOA ? VarClientID.TOA_CLIENT_NAME0 : VarClientID.TFA_CLIENT_NAME0;
      for (int i = 0; i < (raid == Raid.TOB ? 5 : 8); i++)
        roster.add(clean(client.getVarcStrValue(first + i)));
    }
    roster.remove("");
    return roster;
  }

  boolean accept(
      Raid raid,
      long run,
      String local,
      Set<String> roster,
      String raw,
      IntFunction<String> names) {
    String me = clean(local), line = clean(raw);
    if (me.isEmpty() || !roster.contains(me)) return false;
    if (line.endsWith(".")) line = line.substring(0, line.length() - 1);
    for (String who : roster) {
      if (who.equals(me) || who.isEmpty()) continue;
      String prefix = who + (raid == Raid.COX ? " - " : " found something special: ");
      String item;
      if (line.startsWith(prefix)) item = line.substring(prefix.length());
      else if (raid == Raid.TFA && line.startsWith("special loot: " + who + " - "))
        item = line.substring(("special loot: " + who + " - ").length());
      else if (raid == Raid.TFA
          && line.startsWith("special loot: ")
          && line.length() > 17 + who.length()
          && line.endsWith(" (" + who + ")"))
        item = line.substring(14, line.length() - who.length() - 3);
      else continue;
      if (item.startsWith("1 x ")) item = item.substring(4);
      if (item.isEmpty()) continue;
      for (int id : raid.uniques) {
        String expected = clean(names.apply(id));
        if (!item.equals(expected) && !item.equals(expected.replace(" (uncharged)", ""))) continue;
        String key = me + "/" + raid + "/" + who;
        if (Objects.equals(seen.get(key), run)) return false;
        if (seen.size() >= 512) seen.clear();
        seen.put(key, run);
        return true;
      }
    }
    return false;
  }

  boolean matches(
      Client client,
      ChatMessage event,
      List<RaidRewardDetector> detectors,
      ClaimWindow window,
      ItemManager prices,
      RaidLootAnnouncerConfig cfg) {
    if (!server(event.getType())
        || client.getGameState() != GameState.LOGGED_IN
        || client.getLocalPlayer() == null
        || !client.getTopLevelWorldView().isInstance()) return false;
    String line = clean(event.getMessage());
    if (!line.contains(" - ")
        && !line.contains(" found something special: ")
        && !line.startsWith("special loot: ")) return false;
    String local = client.getLocalPlayer().getName();
    for (RaidRewardDetector d : detectors) {
      if (!Settings.raid(cfg, d.raid)
          || client.getVarbitValue(d.activity) <= 0
          || !d.eligible(client)) continue;
      if (accept(
          d.raid,
          window.run(local, d.raid),
          local,
          party(client, d.raid),
          line,
          id -> prices.getItemComposition(id).getName())) return true;
    }
    return false;
  }

  static void play(TeamMode mode, AudioManager audio, RaidLootAnnouncerConfig cfg) {
    if (mode == TeamMode.OFF || !cfg.enabled() || cfg.mute()) return;
    SoundSlot slot = mode == TeamMode.SPLIT ? SoundSlot.TEAM_SPLIT : SoundSlot.TEAM_FFA;
    slot.play(audio, cfg, () -> {});
  }
}
