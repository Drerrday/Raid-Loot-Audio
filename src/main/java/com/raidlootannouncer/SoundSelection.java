package com.raidlootannouncer;

enum SoundSelection {
  ORDINARY("normalchest.wav", "1mPlus.wav"),
  MY_FFA("ffa_mypurple.wav"),
  SPLIT("split_mypurple.wav"),
  TEAM_FFA("ffa_teammatepurple.wav", "teammate_ffa.wav"),
  TEAM_SPLIT("split_teammatepurple.wav"),
  MEGA("megarare.wav"),
  ENTRANCE("entrance.wav", "Drumroll.wav");
  static final java.util.List<SoundSelection> PACK = java.util.List.of(values());
  final String file;

  final String oldName;

  SoundSelection(String file) {
    this(file, null);
  }

  SoundSelection(String file, String oldName) {
    this.oldName = oldName;
    this.file = file;
  }

  boolean matches(String name) {
    return file.equalsIgnoreCase(name) || name.equalsIgnoreCase(oldName);
  }
}
