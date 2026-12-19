package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import javax.swing.*;
import net.runelite.client.config.ConfigManager;
import org.junit.*;
import org.junit.rules.TemporaryFolder;

public class SoundPickerTest {
  @Rule public TemporaryFolder temp = new TemporaryFolder();
  private final ConfigManager manager = mock(ConfigManager.class);
  private final RaidLootAnnouncerConfig cfg =
      new RaidLootAnnouncerConfig() {
        public String purplePath() {
          return "old.wav";
        }

        public String soundPack() {
          return "/pack/split_mypurple.wav";
        }
      };

  private void choose(String path) throws Exception {
    CountDownLatch finished = new CountDownLatch(1);
    SwingUtilities.invokeAndWait(
        () -> {
          SoundPicker picker =
              new SoundPicker(
                  cfg,
                  manager,
                  new AudioManager(
                      null,
                      () -> true,
                      null,
                      new SoundPack(
                          () ->
                              net.runelite.client.util.Filepath.Unchecked.getRooted(
                                  temp.getRoot().toPath()))));
          JPanel list =
              (JPanel) ((BorderLayout) picker.getLayout()).getLayoutComponent(BorderLayout.CENTER);
          assertEquals(7, list.getComponentCount());
          JButton select = (JButton) ((JPanel) list.getComponent(1)).getComponent(2);
          select.addPropertyChangeListener(
              "enabled",
              e -> {
                if (Boolean.TRUE.equals(e.getNewValue())) finished.countDown();
              });
          picker.select(
              SoundSlot.MY_FFA,
              net.runelite.client.util.Filepath.Unchecked.getRooted(Paths.get(path)));
        });
    assertTrue(finished.await(5, TimeUnit.SECONDS));
  }

  @Test
  public void acceptsAnyWavName() throws Exception {
    Path path = temp.getRoot().toPath().resolve("Big Win 42.WaV");
    try (InputStream input = getClass().getResourceAsStream("/sounds/normalchest.wav")) {
      Files.copy(input, path);
    }
    choose(path.toString());
    verify(manager)
        .setConfiguration(eq("raidlootannouncer"), eq("purplePath"), endsWith("/Big Win 42.WaV"));
    verifyNoMoreInteractions(manager);
  }

  @Test
  public void invalidKeepsPreviousSelection() throws Exception {
    Path path = temp.newFile("bad.wav").toPath();
    Files.writeString(path, "broken");
    choose(path.toString());
    verifyNoInteractions(manager);
  }

  @Test
  public void distinctPathsAndSharedPack() {
    assertEquals(7, java.util.Arrays.stream(SoundSlot.values()).map(s -> s.key).distinct().count());
    assertEquals("/pack/split_mypurple.wav", SoundSlot.MY_SPLIT.path(cfg));
    assertEquals("/pack/split_mypurple.wav", SoundSlot.TEAM_SPLIT.path(cfg));
    assertEquals("old.wav", SoundSlot.MY_FFA.path(cfg));
    assertEquals("", SoundSlot.TEAM_FFA.path(cfg));
  }

  @Test
  public void resetOnlyAffectsSelectedRow() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          SoundPicker picker = new SoundPicker(cfg, manager, null);
          JPanel list =
              (JPanel) ((BorderLayout) picker.getLayout()).getLayoutComponent(BorderLayout.CENTER);
          JPanel row = (JPanel) list.getComponent(1);
          ((JButton) row.getComponent(4)).doClick(0);
        });
    verify(manager).unsetConfiguration("raidlootannouncer", "purplePath");
    verifyNoMoreInteractions(manager);
  }
}
