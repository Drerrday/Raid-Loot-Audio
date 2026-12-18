package com.raidlootannouncer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import java.util.concurrent.*;
import net.runelite.client.audio.AudioPlayer;
import org.junit.Test;

public class AudioManagerTest {
  @Test
  public void everySlotUsesRuneLiteWithMasterGain() throws Exception {
    RaidLootAnnouncerConfig cfg =
        new RaidLootAnnouncerConfig() {
          public int volume() {
            return 50;
          }
        };
    for (SoundSlot slot : SoundSlot.values()) {
      AudioPlayer player = mock(AudioPlayer.class);
      CountDownLatch started = new CountDownLatch(1);
      try (AudioManager audio = new AudioManager(player, () -> false)) {
        slot.play(audio, cfg, started::countDown);
        assertTrue(started.await(3, TimeUnit.SECONDS));
        verify(player).play(any(InputStream.class), eq((float) (20 * Math.log10(0.5))));
      }
    }
  }
}
