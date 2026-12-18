package com.raidlootannouncer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayDeque;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.util.Filepath;
import org.slf4j.*;

final class AudioManager implements AutoCloseable {
  private static final Logger LOG = LoggerFactory.getLogger(AudioManager.class);
  private static final int LIMIT = 10 * 1024 * 1024;
  private final ScheduledExecutorService executor;
  private final ArrayDeque<Runnable> queue = new ArrayDeque<>();
  private final BooleanSupplier muted;
  private final AudioPlayer player;
  final SoundPack library;
  private ScheduledFuture<?> pending;
  private long epoch;
  private boolean closed;

  synchronized void cancelPending() {
    epoch++;
    queue.clear();
    if (pending != null) pending.cancel(false);
    pending = null;
  }

  AudioManager(
      AudioPlayer player,
      BooleanSupplier muted,
      ScheduledExecutorService executor,
      SoundPack library) {
    this.player = player;
    this.muted = muted;
    this.executor = executor;
    this.library = library;
  }

  static final class Wave {
    final byte[] bytes;
    final long millis;

    Wave(byte[] bytes, long millis) {
      this.bytes = bytes;
      this.millis = millis;
    }
  }

  static Wave load(SoundPack library, String path, SoundSelection fallback) throws Exception {
    if (!path.isBlank()) {
      try {
        return readCustom(library.file(path));
      } catch (Exception bad) {
        LOG.warn("Custom WAV unavailable ({}), using bundled {}", bad.toString(), fallback);
      }
    }
    try (InputStream input = AudioManager.class.getResourceAsStream("/sounds/" + fallback.file)) {
      return validate(input);
    }
  }

  static Wave readCustom(Filepath file) throws Exception {
    if (!file.getFileName().toLowerCase(java.util.Locale.ROOT).endsWith(".wav")
        || !file.isFile()
        || file.size() > LIMIT) throw new IOException("Expected a WAV up to 10 MiB");
    try (InputStream input = file.openInputStream()) {
      return validate(input);
    }
  }

  private static Wave validate(InputStream input) throws Exception {
    byte[] bytes = input.readNBytes(LIMIT + 1);
    if (bytes.length < 44 || bytes.length > LIMIT) throw new IOException("Invalid WAV size");
    ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
    if (b.getInt() != 0x46464952 || b.getInt() != bytes.length - 8 || b.getInt() != 0x45564157)
      throw new IOException("Expected RIFF/WAVE");

    // Check the declared duration and bounds before handing the complete WAV to RuneLite.
    int frame = 0, rate = 0;
    while (b.remaining() >= 8) {
      int id = b.getInt(), size = b.getInt();
      if (size < 0 || size > b.remaining()) throw new IOException("Incomplete WAV");
      int next = b.position() + size + (size & 1);
      if (id == 0x20746d66) { // fmt
        if (frame != 0 || size < 16 || b.getShort() != 1) throw new IOException("Expected PCM");
        int channels = b.getShort();
        rate = b.getInt();
        int byteRate = b.getInt();
        frame = b.getShort();
        if (channels < 1
            || channels > 2
            || rate < 8000
            || rate > 96000
            || frame != channels * 2
            || byteRate != rate * frame
            || b.getShort() != 16)
          throw new IOException("Expected 16-bit mono/stereo PCM, 8–96 kHz");
      } else if (id == 0x61746164) { // data
        if (frame == 0 || size == 0 || size % frame != 0 || size > rate * frame * 15)
          throw new IOException("Expected up to 15 seconds of complete PCM frames");
        return new Wave(bytes, (size / frame * 1000L + rate - 1) / rate);
      }
      if (next > bytes.length) break;
      b.position(next);
    }
    throw new IOException("Missing WAV data");
  }

  synchronized void play(String path, SoundSelection sound, double volume, Runnable started) {
    if (closed || volume <= 0 || muted.getAsBoolean()) return;
    if (queue.size() >= 5) {
      LOG.warn("Raid loot audio queue full, dropping sound");
      return;
    }
    long ticket = epoch;
    queue.add(
        () -> {
          long delay = 0;
          try {
            Wave wave = load(library, path, sound);
            synchronized (this) {
              if (ticket != epoch || muted.getAsBoolean()) return;
            }
            player.play(
                new ByteArrayInputStream(wave.bytes),
                (float) (20 * Math.log10(Math.min(1, volume))));
            delay = wave.millis;
            started.run();
          } catch (Exception failure) {
            LOG.warn("Raid loot audio playback failed", failure);
          } finally {
            synchronized (this) {
              if (ticket == epoch) schedule(delay);
            }
          }
        });
    if (pending == null) schedule(0);
  }

  // Keep the timer active between clips even when the queue is momentarily empty.
  private void schedule(long delay) {
    long ticket = epoch;
    pending =
        executor.schedule(
            () -> {
              Runnable next;
              synchronized (this) {
                if (ticket != epoch) return;
                next = queue.poll();
                if (next == null) pending = null;
              }
              if (next != null) next.run();
            },
            delay,
            TimeUnit.MILLISECONDS);
  }

  @Override
  public synchronized void close() {
    closed = true;
    cancelPending();
  }
}
