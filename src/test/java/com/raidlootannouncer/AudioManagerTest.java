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
      ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
      try (AudioManager audio = new AudioManager(player, () -> false, executor, null)) {
        slot.play(audio, cfg, started::countDown);
        assertTrue(started.await(3, TimeUnit.SECONDS));
        verify(player).play(any(InputStream.class), eq((float) (20 * Math.log10(0.5))));
      } finally {
        executor.shutdownNow();
      }
    }
  }

  @Test
  public void cancellationDropsQueuedClipsWithoutStoppingRuneLite() throws Exception {
    ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
    ScheduledFuture<?> future = mock(ScheduledFuture.class);
    java.util.List<Runnable> tasks = new java.util.ArrayList<>();
    doAnswer(
            call -> {
              tasks.add(call.getArgument(0));
              return future;
            })
        .when(executor)
        .schedule(any(Runnable.class), anyLong(), eq(TimeUnit.MILLISECONDS));
    AudioPlayer player = mock(AudioPlayer.class);
    try (AudioManager audio = new AudioManager(player, () -> false, executor, null)) {
      audio.play("", SoundSelection.MEGA, 1, () -> {});
      audio.play("", SoundSelection.SPLIT, 1, () -> {});
      assertEquals(1, tasks.size());
      tasks.get(0).run();
      verify(executor)
          .schedule(any(Runnable.class), longThat(delay -> delay > 0), eq(TimeUnit.MILLISECONDS));
      audio.cancelPending();
      verify(future).cancel(false);
      tasks.get(1).run();
      verify(player, times(1)).play(any(InputStream.class), eq(0f));
    }
    verify(executor, never()).shutdownNow();
  }
}
