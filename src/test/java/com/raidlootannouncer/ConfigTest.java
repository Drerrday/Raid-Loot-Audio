package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;

import java.awt.*;
import javax.swing.*;
import net.runelite.client.config.*;
import org.junit.Test;

public class ConfigTest {
  @Test
  public void oneVisibleVolumeAndNoSoundPathsOrDelays() {
    int volumes = 0, paths = 0;
    for (var method : RaidLootAnnouncerConfig.class.getDeclaredMethods()) {
      ConfigItem item = method.getAnnotation(ConfigItem.class);
      if (item == null) continue;
      String key = item.keyName();
      assertFalse(key.endsWith("Override") || key.endsWith("Delay"));
      if (key.endsWith("Path")) {
        assertTrue(item.hidden());
        paths++;
      }
      if (key.equalsIgnoreCase("volume") || key.endsWith("Volume")) {
        assertFalse(item.hidden());
        volumes++;
      }
    }
    assertEquals(1, volumes);
    assertEquals(7, paths);
  }

  @Test
  public void masterGain() {
    RaidLootAnnouncerConfig cfg =
        new RaidLootAnnouncerConfig() {
          public int volume() {
            return 60;
          }
        };
    assertEquals(0.60, Settings.gain(cfg), 0.00001);
  }

  private int count(Container parent, Class<?> type) {
    int n = 0;
    for (Component child : parent.getComponents()) {
      if (type.isInstance(child)) n++;
      if (child instanceof Container) n += count((Container) child, type);
    }
    return n;
  }

  @Test
  public void sidebarOnlyHasMasterSliderAndLootMode() throws Exception {
    SwingUtilities.invokeAndWait(
        () -> {
          RaidLootAnnouncerPanel panel =
              new RaidLootAnnouncerPanel(
                  new SessionStatistics(),
                  new AudioManager(null, () -> true, null, null),
                  c -> {},
                  mode -> {},
                  new RaidLootAnnouncerConfig() {},
                  mock(ConfigManager.class));
          assertEquals(1, count(panel, JSlider.class));
          assertEquals(1, count(panel, JComboBox.class));
          panel.shutdown();
        });
  }
}
