package com.raidlootannouncer;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

final class SoundPack {
  static final String KEY = "soundPack";

  private SoundPack() {}

  // Keep actual case for case-sensitive file systems. Commit all paths in one profile setting.
  static String validate(Path folder) throws IOException {
    if (!folder.isAbsolute() || !Files.isDirectory(folder) || !Files.isReadable(folder))
      throw new IOException("Select a readable local folder.");
    Map<SoundSelection, Path> files = new EnumMap<>(SoundSelection.class);
    try (DirectoryStream<Path> entries = Files.newDirectoryStream(folder)) {
      for (Path entry : entries) {
        for (SoundSelection cue : SoundSelection.values()) {
          if (!cue.file.equalsIgnoreCase(entry.getFileName().toString())) continue;
          if (files.put(cue, entry) != null) throw new IOException("Duplicate " + cue.file);
        }
      }
    }
    StringJoiner paths = new StringJoiner("\n");
    for (SoundSelection cue : SoundSelection.values()) {
      Path file = files.get(cue);
      if (file == null) throw new IOException("Missing " + cue.file);
      String path = file.toString();
      if (path.indexOf('\n') >= 0 || path.indexOf('\r') >= 0 || Files.isSymbolicLink(file))
        throw new IOException("Use a regular local file for " + cue.file);
      try {
        AudioManager.readCustom(path);
      } catch (Exception bad) {
        throw new IOException(
            "Cannot read " + cue.file + ". Check PCM format, size and length.", bad);
      }
      paths.add(path);
    }
    return paths.toString();
  }

  static String resolve(String pack, SoundSelection cue, String override) {
    if (!override.isBlank()) return override.trim();
    for (String path : pack.split("\n")) {
      int pos = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
      if (pos >= 0 && cue.file.equalsIgnoreCase(path.substring(pos + 1))) return path;
    }
    return "";
  }
}
