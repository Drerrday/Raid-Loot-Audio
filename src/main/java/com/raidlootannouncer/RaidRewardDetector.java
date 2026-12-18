package com.raidlootannouncer;

import java.util.*;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.client.game.ItemManager;

abstract class RaidRewardDetector {
  final Raid raid;
  final int group, inventory, activity;

  RaidRewardDetector(Raid raid, int group, int inventory, int activity) {
    this.raid = raid;
    this.group = group;
    this.inventory = inventory;
    this.activity = activity;
  }

  boolean eligible(Client client) {
    return true;
  }

  String mode(Client client) {
    return "Unknown";
  }

  RewardEvent snapshot(Client client, ItemManager prices, String player, long run) {
    if (client.getGameState() != GameState.LOGGED_IN || !eligible(client)) return null;
    ItemContainer box = client.getItemContainer(inventory);
    if (box == null) return null;
    Map<Integer, Long> items = new HashMap<>();
    for (Item item : box.getItems()) {
      if (item.getId() == -1) continue;
      if (item.getId() <= 0 || item.getQuantity() <= 0) return null;
      int id = Raid.base(prices.canonicalize(item.getId()));
      items.merge(id, (long) item.getQuantity(), Math::addExact);
    }
    if (items.isEmpty()) return null;
    return new RewardEvent(
        raid,
        player,
        mode(client),
        "Widget " + group + " / inventory " + inventory,
        run,
        client.getTickCount(),
        items,
        LootValuationService.total(items, id -> prices.getItemPriceWithSource(id, false)),
        true);
  }
}
