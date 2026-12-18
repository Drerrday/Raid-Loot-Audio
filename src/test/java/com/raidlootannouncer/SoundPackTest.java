package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.io.*;
import java.nio.file.*;
import java.util.Locale;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class SoundPackTest {
  @Rule public TemporaryFolder temporary = new TemporaryFolder();
  private Path folder;

  @Before
  public void populate() throws IOException {
    folder = temporary.newFolder("My sound pack").toPath();
    for (SoundSelection cue : SoundSelection.values()) {
      try (InputStream in = getClass().getResourceAsStream("/sounds/" + cue.file)) {
        Files.copy(in, folder.resolve(cue.file.toLowerCase(Locale.ROOT)));
      }
    }
  }

  @Test
  public void matchesCaseAndIgnoresUnrelatedFiles() throws Exception {
    Files.writeString(folder.resolve("other.wav"), "ignored");
    String pack = SoundPack.validate(folder);
    for (SoundSelection cue : SoundSelection.values()) {
      String path = SoundPack.resolve(pack, cue, "");
      assertEquals(folder.resolve(cue.file.toLowerCase(Locale.ROOT)), Paths.get(path));
      assertTrue(AudioManager.readCustom(path).samples.length > 0);
    }
  }

  @Test
  public void missingFileRejectsWholePack() throws Exception {
    Files.move(folder.resolve("megarare.wav"), folder.resolve("other.wav"));
    assertTrue(
        assertThrows(IOException.class, () -> SoundPack.validate(folder))
            .getMessage()
            .contains("MegaRare.WAV"));
  }

  @Test
  public void corruptFileRejectsWholePack() throws Exception {
    Files.writeString(folder.resolve("teammate_ffa.wav"), "broken");
    assertTrue(
        assertThrows(IOException.class, () -> SoundPack.validate(folder))
            .getMessage()
            .contains("teammate_ffa.WAV"));
  }

  @Test
  public void splitAndOverride() throws Exception {
    String pack = SoundPack.validate(folder);
    RaidLootAnnouncerConfig split =
        new RaidLootAnnouncerConfig() {
          public TeamMode teamMode() {
            return TeamMode.SPLIT;
          }
        };
    SoundSelection mine = Settings.personal(split, RewardEvent.Category.PURPLE).cue;
    assertEquals(
        folder.resolve("split_mypurple.wav").toString(), SoundPack.resolve(pack, mine, ""));
    assertEquals(
        SoundPack.resolve(pack, mine, ""), SoundPack.resolve(pack, SoundSlot.TEAM_SPLIT.cue, ""));
    assertEquals("other.wav", SoundPack.resolve(pack, mine, "other.wav"));
    assertEquals("", SoundPack.resolve("", mine, ""));
  }

  @Test
  public void removeOnlyUnsetsPack() throws Exception {
    String manifest = SoundPack.validate(folder);
    ConfigManager manager = mock(ConfigManager.class);
    SwingUtilities.invokeAndWait(
        () -> {
          SoundPackPanel panel =
              new SoundPackPanel(
                  new RaidLootAnnouncerConfig() {
                    public String soundPack() {
                      return manifest;
                    }
                  },
                  manager);
          ((JButton) panel.getComponent(1)).doClick(0);
        });
    verify(manager).unsetConfiguration("raidlootannouncer", SoundPack.KEY);
    verifyNoMoreInteractions(manager);
    assertEquals(manifest, SoundPack.validate(folder));
  }

  @Test
  public void removedFileFallsBack() throws Exception {
    String pack = SoundPack.validate(folder);
    SoundSelection cue = SoundSelection.MEGA;
    Files.move(folder.resolve("megarare.wav"), folder.resolve("other.wav"));
    assertArrayEquals(
        AudioManager.load("", cue).samples,
        AudioManager.load(SoundPack.resolve(pack, cue, ""), cue).samples);
  }
}
