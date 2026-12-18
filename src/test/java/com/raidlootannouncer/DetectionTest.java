package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.util.*;
import net.runelite.api.*;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;
import org.junit.*;

public class DetectionTest {
  private final Client client = mock(Client.class);
  private final ItemManager manager = mock(ItemManager.class);
  private final ItemContainer box = mock(ItemContainer.class);

  @Before
  public void setup() {
    when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
    WorldView view = mock(WorldView.class);
    when(client.getTopLevelWorldView()).thenReturn(view);
    when(view.isInstance()).thenReturn(true);
    when(manager.canonicalize(anyInt())).thenAnswer(i -> i.getArgument(0));
  }

  @Test
  public void emptyOrMissing() {
    CoxRewardDetector d = new CoxRewardDetector();
    assertNull(d.snapshot(client, manager, "Me", 0));
    when(client.getItemContainer(581)).thenReturn(box);
    when(box.getItems()).thenReturn(new Item[] {new Item(-1, 0)});
    assertNull(d.snapshot(client, manager, "Me", 0));
  }

  @Test
  public void notesAndQuantities() {
    when(client.getItemContainer(581)).thenReturn(box);
    when(box.getItems()).thenReturn(new Item[] {new Item(416, 10), new Item(415, 5)});
    when(manager.canonicalize(416)).thenReturn(415);
    when(manager.getItemPriceWithSource(415, false)).thenReturn(70000L);
    when(client.getVarbitValue(VarbitID.RAIDS_CHALLENGE_MODE)).thenReturn(1);
    RewardEvent event = new CoxRewardDetector().snapshot(client, manager, "Me", 1);
    assertEquals("Challenge", event.mode);
    assertEquals(1050000, event.value.getAsLong());
    assertEquals(Map.of(415, 15L), event.items);
  }

  @Test
  public void expert() {
    when(client.getItemContainer(811)).thenReturn(box);
    when(box.getItems()).thenReturn(new Item[] {new Item(27277, 1)});
    when(client.getVarbitValue(VarbitID.TOA_CLIENT_RAID_LEVEL)).thenReturn(300);
    RewardEvent event = new ToaRewardDetector().snapshot(client, manager, "Me", 1);
    assertEquals("Expert (300)", event.mode);
    assertTrue(event.uniques.contains(27277));
  }

  @Test
  public void archiveSpectator() {
    when(client.getItemContainer(1029)).thenReturn(box);
    when(box.getItems()).thenReturn(new Item[] {new Item(34717, 1)});
    when(client.getVarbitValue(VarbitID.TFA_CLIENT_SPECTATE_MODE)).thenReturn(1, 0);
    TfaRewardDetector detector = new TfaRewardDetector();
    assertNull(detector.snapshot(client, manager, "Me", 1));
    assertTrue(detector.snapshot(client, manager, "Me", 1).uniques.contains(34717));
  }

  @Test
  public void tobPair() {
    TobRewardDetector d = new TobRewardDetector();
    assertEquals(23, d.group);
    assertEquals(612, d.inventory);
  }

  @Test
  public void preview() {
    List<RewardEvent.Category> results = new ArrayList<>();
    RewardEventCoordinator coordinator =
        new RewardEventCoordinator(
            new RaidLootAnnouncerConfig() {},
            (c, started) -> {
              results.add(c);
              started.run();
            });
    String initial = coordinator.stats.display();
    coordinator.preview(RewardEvent.Category.PURPLE);
    assertEquals(List.of(RewardEvent.Category.PURPLE), results);
    assertEquals(initial, coordinator.stats.display());
  }

  @Test
  public void transientExpiry() {
    ClaimWindow w = new ClaimWindow();
    w.open(new TobRewardDetector());
    w.tick();
    w.tick();
    w.tick();
    assertNull(w.pending());
  }
}
