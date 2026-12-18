package com.raidlootannouncer;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import net.runelite.client.audio.AudioPlayer;
import org.slf4j.*;

final class AudioManager implements AutoCloseable {
  private static final Logger LOG = LoggerFactory.getLogger(AudioManager.class);
  private static final int LIMIT = 10 * 1024 * 1024;
  private final ThreadPoolExecutor worker =
      new ThreadPoolExecutor(
          1,
          1,
          10,
          TimeUnit.SECONDS,
          new ArrayBlockingQueue<>(5),
          r -> {
            Thread t = new Thread(r, "Raid loot audio");
            t.setDaemon(true);
            return t;
          });
  private final BooleanSupplier muted;
  private volatile long epoch;

  void cancelPending() {
    epoch++;
    worker.getQueue().clear();
  }

  private final AudioPlayer player;

  AudioManager(AudioPlayer player, BooleanSupplier muted) {
    this.player = player;
    this.muted = muted;
  }

  static final class Wave {
    final byte[] bytes;
    final long millis;

    Wave(byte[] bytes, long millis) {
      this.bytes = bytes;
      this.millis = millis;
    }
  }

  static Wave load(String path, SoundSelection fallback) throws Exception {
    if (!path.isBlank()) {
      try {
        return readCustom(path);
      } catch (Exception bad) {
        LOG.warn("Custom WAV unavailable ({}), using bundled {}", bad.toString(), fallback);
      }
    }
    try (InputStream input = AudioManager.class.getResourceAsStream("/sounds/" + fallback.file)) {
      return validate(input);
    }
  }

  static Wave readCustom(String path) throws Exception {
    if (!path.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")
        || path.startsWith("\\\\")
        || path.startsWith("//")) throw new IOException("Expected a local WAV");
    Path file = Paths.get(path);
    if (!file.isAbsolute()
        || !Files.isRegularFile(file)
        || !Files.isReadable(file)
        || Files.size(file) > LIMIT)
      throw new IOException("Expected readable absolute WAV path up to 10 MiB");
    try (InputStream input = Files.newInputStream(file)) {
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

  void play(String path, SoundSelection sound, double volume, Runnable started) {
    if (volume <= 0 || muted.getAsBoolean()) return;
    long ticket = epoch;

    try {
      worker.execute(
          () -> {
            try {
              Wave wave = load(path, sound);
              if (ticket != epoch || worker.isShutdown() || muted.getAsBoolean()) return;
              float gainDb = (float) (20 * Math.log10(Math.min(1, volume)));
              player.play(new ByteArrayInputStream(wave.bytes), gainDb);
              started.run();
              // AudioPlayer starts asynchronously. Space queued alerts on this worker only.
              Thread.sleep(wave.millis);
            } catch (InterruptedException stopped) {
              Thread.currentThread().interrupt();
            } catch (Exception failure) {
              LOG.warn("Raid loot audio playback failed", failure);
            }
          });
    } catch (RejectedExecutionException full) {
      LOG.warn("Raid loot audio queue full or stopped, dropping sound");
    }
  }

  @Override
  public void close() {
    worker.shutdownNow();
  }
}
