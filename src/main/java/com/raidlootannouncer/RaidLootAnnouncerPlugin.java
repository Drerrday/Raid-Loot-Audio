package com.raidlootannouncer;

import com.google.inject.Provides;
import java.util.*;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.*;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.*;
import org.slf4j.*;

@PluginDescriptor(
    internalName = "raid-loot-announcer",
    name = "Raid Loot Announcer",
    description = "Custom audio for personal raid chest rewards",
    tags = {"loot", "sound", "cox", "tob", "toa", "tfa"})
public class RaidLootAnnouncerPlugin extends Plugin {
  private static final Logger LOG = LoggerFactory.getLogger(RaidLootAnnouncerPlugin.class);
  @Inject private net.runelite.client.audio.AudioPlayer audioPlayer;
  @Inject private java.util.concurrent.ScheduledExecutorService executor;
  @Inject private Client client;
  @Inject private ConfigManager configManager;
  @Inject private ClientToolbar toolbar;
  @Inject private ItemManager prices;
  @Inject private RaidLootAnnouncerConfig cfg;
  private final List<RaidRewardDetector> detectors =
      List.of(
          new CoxRewardDetector(),
          new TobRewardDetector(),
          new ToaRewardDetector(),
          new TfaRewardDetector());
  private final TeamPurple team = new TeamPurple();
  private final ClaimWindow window = new ClaimWindow();
  private RewardEventCoordinator coordinator;
  private AudioManager audio;
  private RaidLootAnnouncerPanel panel;
  private NavigationButton button;
  private final LootEntrance entrance = new LootEntrance();
  private boolean checkEntry = true;

  @Provides
  RaidLootAnnouncerConfig config(ConfigManager manager) {
    return manager.getConfig(RaidLootAnnouncerConfig.class);
  }

  @Override
  protected void startUp() {
    audio =
        new AudioManager(
            audioPlayer,
            () -> cfg.mute() || !cfg.enabled(),
            executor,
            new SoundPack(this::getPluginDirectory));
    if (coordinator == null)
      coordinator =
          new RewardEventCoordinator(
              cfg, (c, started) -> Settings.personal(cfg, c).play(audio, cfg, started));
    panel =
        new RaidLootAnnouncerPanel(
            coordinator.stats,
            audio,
            coordinator::preview,
            mode -> TeamPurple.play(mode, audio, cfg),
            cfg,
            configManager);
    button =
        NavigationButton.builder()
            .tooltip("Raid Loot Announcer")
            .icon(RaidLootAnnouncerPanel.icon())
            .panel(panel)
            .priority(8)
            .build();
    toolbar.addNavigation(button);
    checkEntry = true;
  }

  @Override
  protected void shutDown() {
    toolbar.removeNavigation(button);
    panel.shutdown();
    window.logout();
    entrance.reset();
    audio.close();
  }

  @Subscribe
  public void onGameStateChanged(GameStateChanged e) {
    checkEntry = true;
    switch (e.getGameState()) {
      case LOGGED_IN:
        break;
      case LOADING:
        window.close();
        break;
      default:
        window.logout();
        entrance.reset();
        audio.cancelPending();
    }
  }

  @Subscribe
  public void onVarbitChanged(VarbitChanged e) {
    for (RaidRewardDetector d : detectors)
      if (e.getVarbitId() == d.activity) {
        checkEntry = true;
        break;
      }
  }

  private void playEntrance(Raid raid) {
    if (raid != null && cfg.entrance() && Settings.raid(cfg, raid))
      SoundSlot.ENTRANCE.play(audio, cfg, () -> {});
  }

  @Subscribe
  public void onChatMessage(ChatMessage event) {
    if (client.getGameState() == GameState.LOGGED_IN
        && client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) > 0
        && client.getTopLevelWorldView().isInstance()
        && entrance.chambers(event.getType(), event.getMessage())) playEntrance(Raid.COX);
    if (!cfg.enabled() || cfg.teamMode() == TeamMode.OFF) return;
    if (team.matches(client, event, detectors, window, prices, cfg))
      TeamPurple.play(cfg.teamMode(), audio, cfg);
  }

  @Subscribe
  public void onWidgetLoaded(WidgetLoaded e) {
    for (RaidRewardDetector d : detectors)
      if (e.getGroupId() == d.group) {
        window.open(d);
        return;
      }
  }

  @Subscribe
  public void onWidgetClosed(WidgetClosed e) {
    if (window.pending() != null && window.pending().group == e.getGroupId()) window.close();
  }

  @Subscribe
  public void onGameTick(GameTick tick) {

    Player local = client.getLocalPlayer();
    if (client.getGameState() != GameState.LOGGED_IN || local == null || local.getName() == null) {
      window.close();
      return;
    }
    if (!client.getTopLevelWorldView().isInstance()) {
      entrance.reset();
    } else if (cfg.entrance()) {
      int region = WorldPoint.fromLocalInstance(client, local.getLocalLocation()).getRegionID();
      playEntrance(
          entrance.region(region, client.getVarbitValue(VarbitID.TFA_CLIENT_SPECTATE_MODE) != 0));
    }
    if (!checkEntry && window.pending() == null) return;
    String player = local.getName();
    try {
      if (checkEntry) {
        EnumSet<Raid> active = EnumSet.noneOf(Raid.class);
        for (RaidRewardDetector d : detectors)
          if (client.getVarbitValue(d.activity) > 0) active.add(d.raid);
        window.observe(player, client.getTopLevelWorldView().isInstance(), active);
        checkEntry = false;
      }
      RaidRewardDetector detector = window.pending();
      if (detector == null) return;
      // Read the authoritative inventory after all updates in this server tick.
      RewardEvent reward =
          detector.snapshot(client, prices, player, window.run(player, detector.raid));
      boolean stable = window.stable(reward);
      window.tick();
      if (!stable) return;
      window.close();
      if (cfg.debug())
        LOG.info(
            "Personal {} snapshot, mode {}, source {}, tick {}, stacks {}, GE complete {}",
            reward.raid,
            reward.mode,
            reward.source,
            reward.tick,
            reward.items.size(),
            reward.value.isPresent());
      coordinator.accept(player, reward);
    } catch (RuntimeException invalid) {
      window.close();
      LOG.warn("Unable to verify raid reward", invalid);
    }
  }
}
