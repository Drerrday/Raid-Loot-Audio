package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.io.*;
import java.nio.file.*;
import java.util.Locale;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.util.Filepath;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class SoundPackTest {
  @Rule public TemporaryFolder temporary = new TemporaryFolder();
  private Path folder;
  private SoundPack library;
  private Filepath selection;

  @Before
  public void populate() throws IOException {
    folder = temporary.newFolder("My sound pack").toPath();
    selection = Filepath.Unchecked.getRooted(folder);
    Filepath root = Filepath.Unchecked.getRooted(temporary.getRoot().toPath().resolve("library"));
    library = new SoundPack(() -> root);
    for (SoundSelection cue : SoundSelection.values()) {
      try (InputStream in = getClass().getResourceAsStream("/sounds/" + cue.file)) {
        Files.copy(in, folder.resolve(cue.file.toLowerCase(Locale.ROOT)));
      }
    }
  }

  @Test
  public void matchesCaseAndIgnoresUnrelatedFiles() throws Exception {
    Files.writeString(folder.resolve("other.wav"), "ignored");
    String pack = library.validate(selection);
    for (SoundSelection cue : SoundSelection.values()) {
      String path = SoundPack.resolve(pack, cue, "");
      assertTrue(path.endsWith("/" + cue.file.toLowerCase(Locale.ROOT)));
      assertTrue(AudioManager.readCustom(library.file(path)).bytes.length > 0);
    }
  }

  @Test
  public void missingFileRejectsWholePack() throws Exception {
    Files.move(folder.resolve("megarare.wav"), folder.resolve("other.wav"));
    assertTrue(
        assertThrows(IOException.class, () -> library.validate(selection))
            .getMessage()
            .contains("MegaRare.WAV"));
  }

  @Test
  public void corruptFileRejectsWholePack() throws Exception {
    Files.writeString(folder.resolve("teammate_ffa.wav"), "broken");
    assertTrue(
        assertThrows(IOException.class, () -> library.validate(selection))
            .getMessage()
            .contains("teammate_ffa.WAV"));
  }

  @Test
  public void splitAndOverride() throws Exception {
    String pack = library.validate(selection);
    RaidLootAnnouncerConfig split =
        new RaidLootAnnouncerConfig() {
          public TeamMode teamMode() {
            return TeamMode.SPLIT;
          }
        };
    SoundSelection mine = Settings.personal(split, RewardEvent.Category.PURPLE).cue;
    assertTrue(SoundPack.resolve(pack, mine, "").endsWith("/split_mypurple.wav"));
    assertEquals(
        SoundPack.resolve(pack, mine, ""), SoundPack.resolve(pack, SoundSlot.TEAM_SPLIT.cue, ""));
    assertEquals("other.wav", SoundPack.resolve(pack, mine, "other.wav"));
    assertEquals("", SoundPack.resolve("", mine, ""));
  }

  @Test
  public void removeOnlyUnsetsPack() throws Exception {
    String manifest = library.validate(selection);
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
                  manager,
                  library);
          ((JButton) panel.getComponent(1)).doClick(0);
        });
    verify(manager).unsetConfiguration("raidlootannouncer", SoundPack.KEY);
    verifyNoMoreInteractions(manager);
    assertEquals(manifest, library.validate(selection));
  }

  @Test
  public void removedFileFallsBack() throws Exception {
    String pack = library.validate(selection);
    SoundSelection cue = SoundSelection.MEGA;
    Files.move(folder.resolve("megarare.wav"), folder.resolve("other.wav"));
    String key = SoundPack.resolve(pack, cue, "");
    assertTrue(library.file(key).isFile());
    assertArrayEquals(
        Files.readAllBytes(folder.resolve("other.wav")),
        AudioManager.load(library, key, SoundSelection.SPLIT).bytes);
    library.file(key).delete();
    assertArrayEquals(
        AudioManager.load(library, "", cue).bytes, AudioManager.load(library, key, cue).bytes);
  }
}
