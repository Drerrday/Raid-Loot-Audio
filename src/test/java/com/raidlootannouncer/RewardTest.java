package com.raidlootannouncer;

import static com.raidlootannouncer.RewardEvent.Category.*;
import static org.junit.Assert.*;

import com.raidlootannouncer.RewardEvent.Category;
import java.nio.file.*;
import java.util.*;
import org.junit.*;

public class RewardTest {
  private final SoundPack noDisk =
      new SoundPack(
          () -> {
            throw new AssertionError("Unexpected disk access");
          });

  @Test
  public void sevenSoundSlots() {
    assertEquals(7, SoundSelection.values().length);
    for (TeamMode mode : TeamMode.values()) {
      RaidLootAnnouncerConfig cfg =
          new RaidLootAnnouncerConfig() {
            public TeamMode teamMode() {
              return mode;
            }

            public String purplePath() {
              return "a.wav";
            }

            public String mySplitPath() {
              return "b.wav";
            }
          };
      assertEquals("normalchest.wav", Settings.personal(cfg, ORDINARY).cue.file);
      assertEquals("megarare.wav", Settings.personal(cfg, MEGA).cue.file);
      assertEquals(
          mode == TeamMode.SPLIT ? "split_mypurple.wav" : "ffa_mypurple.wav",
          Settings.personal(cfg, PURPLE).cue.file);
      assertEquals(
          mode == TeamMode.SPLIT ? "b.wav" : "a.wav", Settings.personal(cfg, PURPLE).path(cfg));
    }
    assertEquals("ffa_teammatepurple.wav", SoundSlot.TEAM_FFA.cue.file);
    assertEquals("split_teammatepurple.wav", SoundSlot.TEAM_SPLIT.cue.file);
  }

  @Test
  public void lateUniqueWins() {
    ClaimWindow window = new ClaimWindow();
    window.open(new CoxRewardDetector());
    RewardEvent first = event(Raid.COX, 995, 2000000, 1);
    RewardEvent updated = event(Raid.COX, 20997, -1, 1);
    for (RewardEvent reward : List.of(first, updated, updated)) {
      if (window.stable(reward)) send(reward);
      window.tick();
    }
    assertEquals(List.of(MEGA), played);
  }

  @Test
  public void interruptedSnapshot() {
    ClaimWindow window = new ClaimWindow();
    window.open(new CoxRewardDetector());
    RewardEvent first = event(Raid.COX, 995, 2000000, 1);
    assertFalse(window.stable(first));
    window.logout();
    window.open(new CoxRewardDetector());
    assertFalse(window.stable(first));
    assertFalse(window.stable(null));
    assertFalse(window.stable(first));
  }

  private final List<Category> played = new ArrayList<>();
  private final RaidLootAnnouncerConfig defaults = new RaidLootAnnouncerConfig() {};
  private RewardEventCoordinator coordinator = make(defaults);

  private RewardEventCoordinator make(RaidLootAnnouncerConfig cfg) {
    return new RewardEventCoordinator(
        cfg,
        (c, started) -> {
          played.add(c);
          started.run();
        });
  }

  private RewardEvent event(Raid raid, int item, long gp, int run) {
    return new RewardEvent(
        raid,
        "Me",
        "Unknown",
        "Test",
        run,
        10,
        Map.of(Raid.base(item), 1L),
        gp < 0 ? OptionalLong.empty() : OptionalLong.of(gp),
        true);
  }

  private void send(RewardEvent e) {
    coordinator.accept("Me", e);
  }

  private void ordinary(long gp) {
    send(event(Raid.COX, 995, gp, 1));
  }

  @Test
  public void below() {
    ordinary(999999);
    assertTrue(played.isEmpty());
  }

  @Test
  public void exact() {
    ordinary(1000000);
    assertEquals(List.of(ORDINARY), played);
  }

  @Test
  public void above() {
    ordinary(1000001);
    assertEquals(List.of(ORDINARY), played);
  }

  @Test
  public void purple() {
    send(event(Raid.COX, 21079, 500000, 1));
    assertEquals(List.of(PURPLE), played);
  }

  private void mega(Raid raid, int item) {
    send(event(raid, item, -1, 1));
    assertEquals(List.of(MEGA), played);
  }

  @Test
  public void bow() {
    mega(Raid.COX, 20997);
  }

  @Test
  public void scythe() {
    mega(Raid.TOB, 22486);
  }

  @Test
  public void shadow() {
    mega(Raid.TOA, 27277);
  }

  @Test
  public void obligator() {
    mega(Raid.TFA, 34717);
  }

  @Test
  public void charged() {
    mega(Raid.TFA, 34715);
  }

  @Test
  public void mixed() {
    send(
        new RewardEvent(
            Raid.TOA,
            "Me",
            "Expert",
            "Box",
            1,
            10,
            Map.of(995, 2000000L, 25975, 1L, 27277, 1L),
            OptionalLong.of(50000000),
            true));
    assertEquals(List.of(MEGA), played);
  }

  @Test
  public void noFallthrough() {
    coordinator =
        make(
            new RaidLootAnnouncerConfig() {
              public boolean mega() {
                return false;
              }
            });
    send(event(Raid.COX, 20997, 999999999, 1));
    assertTrue(played.isEmpty());
  }

  @Test
  public void teammate() {
    coordinator.accept("Someone else", event(Raid.COX, 20997, 0, 1));
    send(
        new RewardEvent(
            Raid.COX, "Me", "CM", "Chat", 1, 10, Map.of(20997, 1L), OptionalLong.empty(), false));
    assertTrue(played.isEmpty());
    assertTrue(coordinator.stats.display().contains("Rewards 0"));
  }

  @Test
  public void duplicate() {
    ordinary(2000000);
    ordinary(2000000);
    assertEquals(List.of(ORDINARY), played);
  }

  @Test
  public void reopen() {
    ordinary(2000000);
    send(event(Raid.COX, 20997, 0, 1));
    assertEquals(List.of(ORDINARY), played);
    assertTrue(coordinator.stats.display().contains("Rewards 1"));
  }

  @Test
  public void distinct() {
    ordinary(2000000);
    send(event(Raid.COX, 995, 2000000, 2));
    assertEquals(List.of(ORDINARY, ORDINARY), played);
  }

  @Test
  public void invalidWav() throws Exception {
    Path path = Files.createTempFile("invalid", ".wav");
    try {
      Files.writeString(path, "not a wave");
      assertArrayEquals(
          AudioManager.load(noDisk, "", SoundSelection.SPLIT).bytes,
          AudioManager.load(noDisk, path.toString(), SoundSelection.SPLIT).bytes);
    } finally {
      Files.deleteIfExists(path);
    }
  }

  @Test
  public void bundledAudio() throws Exception {
    Set<Integer> hashes = new HashSet<>();
    for (SoundSelection s : SoundSelection.values()) {
      AudioManager.Wave p = AudioManager.load(noDisk, "", s);
      assertEquals(
          16,
          java.nio.ByteBuffer.wrap(p.bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).getShort(34));
      assertTrue(p.bytes.length > 100000);
      hashes.add(Arrays.hashCode(p.bytes));
    }
    assertEquals(6, hashes.size());
  }

  @Test
  public void mute() {
    coordinator =
        make(
            new RaidLootAnnouncerConfig() {
              public boolean mute() {
                return true;
              }
            });
    ordinary(2000000);
    assertTrue(played.isEmpty());
  }

  @Test
  public void disabled() {
    coordinator =
        make(
            new RaidLootAnnouncerConfig() {
              public boolean cox() {
                return false;
              }
            });
    ordinary(2000000);
    assertTrue(played.isEmpty());
  }

  @Test
  public void unavailable() {
    ordinary(-1);
    assertTrue(played.isEmpty());
    assertFalse(
        LootValuationService.total(Map.of(1, 2L, 2, 1L), id -> id == 1 ? 2000000 : 0).isPresent());
  }

  @Test
  public void overflow() {
    assertFalse(LootValuationService.total(Map.of(1, 2L), id -> Long.MAX_VALUE).isPresent());
  }

  @Test
  public void aggregate() {
    assertEquals(
        6000000010L,
        LootValuationService.total(Map.of(1, 3L, 2, 10L), id -> id == 1 ? 2000000000 : 1)
            .getAsLong());
  }

  @Test
  public void reset() {
    ordinary(2000000);
    assertTrue(coordinator.stats.display().contains("Ordinary 1 ·"));
    coordinator.stats.reset();
    ordinary(2000000);
    assertTrue(coordinator.stats.display().contains("Rewards 0"));
  }

  @Test
  public void custom() {
    coordinator =
        make(
            new RaidLootAnnouncerConfig() {
              public String additional() {
                return "bad, 995";
              }
            });
    ordinary(1);
    assertEquals(List.of(MEGA), played);
  }

  @Test
  public void removeDefault() {
    coordinator =
        make(
            new RaidLootAnnouncerConfig() {
              public boolean coxMega() {
                return false;
              }
            });
    send(event(Raid.COX, 20997, -1, 1));
    assertEquals(List.of(PURPLE), played);
  }

  @Test
  public void transitions() {
    ClaimWindow w = new ClaimWindow();
    w.observe("Me", false, List.of());
    w.observe("Me", true, List.of(Raid.TFA));
    w.open(new TfaRewardDetector());
    w.logout();
    assertNull(w.pending());
    w.observe("Me", true, List.of(Raid.TFA));
    assertEquals(1, w.run("Me", Raid.TFA));
    w.observe("Me", false, List.of());
    assertEquals(1, w.run("Me", Raid.TFA));
    w.observe("Me", true, List.of(Raid.TFA));
    assertEquals(2, w.run("Me", Raid.TFA));
  }
}
