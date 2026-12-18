package com.raidlootannouncer;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import javax.sound.sampled.*;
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

  AudioManager(BooleanSupplier muted) {
    this.muted = muted;
  }

  static final class Pcm {
    final AudioFormat format;
    final byte[] samples;

    Pcm(AudioFormat format, byte[] samples) {
      this.format = format;
      this.samples = samples;
    }
  }

  static Pcm load(String path, SoundSelection fallback) throws Exception {
    if (!path.isBlank()) {
      try {
        return readCustom(path);
      } catch (Exception bad) {
        LOG.warn("Custom WAV unavailable ({}), using bundled {}", bad.toString(), fallback);
      }
    }
    try (InputStream input = AudioManager.class.getResourceAsStream("/sounds/" + fallback.file)) {
      return decode(input);
    }
  }

  static Pcm readCustom(String path) throws Exception {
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
      return decode(input);
    }
  }

  private static Pcm decode(InputStream input) throws Exception {
    byte[] bytes = input.readNBytes(LIMIT + 1);
    if (bytes.length > LIMIT
        || !AudioFileFormat.Type.WAVE.equals(
            AudioSystem.getAudioFileFormat(new ByteArrayInputStream(bytes)).getType()))
      throw new IOException("Invalid WAV or too large");
    try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
      AudioFormat f = in.getFormat();
      int channels = f.getChannels();
      float rate = f.getSampleRate();
      if (channels < 1
          || channels > 2
          || !(rate >= 8000 && rate <= 96000)
          || in.getFrameLength() <= 0
          || in.getFrameLength() > rate * 15
          || !(AudioFormat.Encoding.PCM_SIGNED.equals(f.getEncoding())
              || AudioFormat.Encoding.PCM_UNSIGNED.equals(f.getEncoding()))
          || f.getFrameSize() != channels * ((f.getSampleSizeInBits() + 7) / 8))
        throw new IOException("Expected mono/stereo PCM, 8–96 kHz, up to 15 seconds");
      AudioFormat out = new AudioFormat(rate, 16, channels, true, false);
      try (AudioInputStream pcm = AudioSystem.getAudioInputStream(out, in)) {
        byte[] data = pcm.readNBytes(LIMIT + 4);
        if (data.length == 0
            || data.length > LIMIT
            || data.length != in.getFrameLength() * out.getFrameSize())
          throw new IOException("Incomplete WAV");
        return new Pcm(out, data);
      }
    }
  }

  void play(String path, SoundSelection sound, double volume, Runnable started) {
    if (volume <= 0 || muted.getAsBoolean()) return;
    long ticket = epoch;

    try {
      worker.execute(
          () -> {
            try {
              Pcm pcm = load(path, sound);
              byte[] data = pcm.samples;
              for (int i = 0; i < data.length; i += 2) {
                int sample = (short) ((data[i] & 255) | (data[i + 1] << 8));
                int scaled = (int) (sample * Math.min(1, volume));
                data[i] = (byte) scaled;
                data[i + 1] = (byte) (scaled >> 8);
              }

              if (ticket != epoch || worker.isShutdown() || muted.getAsBoolean()) return;
              try (SourceDataLine line = AudioSystem.getSourceDataLine(pcm.format)) {
                line.open(pcm.format);
                line.start();
                for (int offset = 0; offset < data.length; ) {
                  if (ticket != epoch || worker.isShutdown() || muted.getAsBoolean()) {
                    line.flush();
                    return;
                  }
                  int n = line.write(data, offset, Math.min(2048, data.length - offset));
                  if (n <= 0) return;
                  if (offset == 0) started.run();
                  offset += n;
                }
                line.drain();
              }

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
