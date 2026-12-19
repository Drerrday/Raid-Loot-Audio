package com.raidlootannouncer;

import com.google.common.hash.Hashing;
import java.io.IOException;
import java.util.*;
import net.runelite.client.util.Filepath;

final class SoundPack {
  static final String KEY = "soundPack";

  interface Directory {
    Filepath get() throws IOException;
  }

  private final Directory directory;

  SoundPack(Directory directory) {
    this.directory = directory;
  }

  // Only a content hash can select a stored file. The original name is a display label.
  Filepath file(String key) throws IOException {
    int slash = key.indexOf('/');
    if (slash != 64 || !key.substring(0, slash).matches("[0-9a-f]{64}"))
      throw new IOException("Choose this WAV again in the sidebar");
    return directory.get().joinSegment(key.substring(0, slash) + ".wav");
  }

  String save(Filepath selected) throws Exception {
    AudioManager.Wave wave = AudioManager.readCustom(selected);
    String key = Hashing.sha256().hashBytes(wave.bytes).toString() + "/" + selected.getFileName();
    Filepath target = file(key);
    target.getParent().createDirectories();
    target.write(wave.bytes);
    return key;
  }

  String validate(Filepath folder) throws IOException {
    if (!folder.isDirectory()) throw new IOException("Select a local folder.");
    Map<SoundSelection, Filepath> files = new EnumMap<>(SoundSelection.class);
    try (java.util.stream.Stream<Filepath> entries = folder.walk(1)) {
      Iterator<Filepath> iterator = entries.iterator();
      while (iterator.hasNext()) {
        Filepath entry = iterator.next();
        if (entry.equals(folder)) continue;
        for (SoundSelection cue : SoundSelection.PACK) {
          if (!cue.matches(entry.getFileName())) continue;
          if (files.put(cue, entry) != null) throw new IOException("Duplicate " + cue.file);
        }
      }
    }
    Filepath ordinary = files.get(SoundSelection.ORDINARY);
    boolean legacy =
        ordinary != null
            && ordinary.getFileName().equalsIgnoreCase(SoundSelection.ORDINARY.oldName);
    StringJoiner paths = new StringJoiner("\n");
    for (SoundSelection cue : SoundSelection.PACK) {
      Filepath file = files.get(cue);
      if (file == null
          && (cue == SoundSelection.ENTRANCE || (legacy && cue == SoundSelection.TEAM_SPLIT)))
        continue;
      if (file == null) throw new IOException("Missing " + cue.file);
      try {
        paths.add(save(file));
      } catch (Exception bad) {
        throw new IOException(
            "Cannot read " + cue.file + ". Check PCM format, size and length.", bad);
      }
    }
    return paths.toString();
  }

  static String resolve(String pack, SoundSelection cue, String override) {
    if (!override.isBlank()) return override.trim();
    for (String path : pack.split("\n")) {
      int pos = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
      if (pos >= 0 && cue.matches(path.substring(pos + 1))) return path;
    }
    // Previously saved packs had a single shared Split cue.
    if (cue == SoundSelection.TEAM_SPLIT) return resolve(pack, SoundSelection.SPLIT, "");
    return "";
  }
}
