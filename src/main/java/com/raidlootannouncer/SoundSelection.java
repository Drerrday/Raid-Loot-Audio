package com.raidlootannouncer;

enum SoundSelection {
  ORDINARY("1mPlus.WAV"),
  MY_FFA("FFA_MyPurple.WAV"),
  SPLIT("Split_MyPurple.WAV"),
  TEAM_FFA("teammate_ffa.WAV"),
  MEGA("MegaRare.WAV"),
  ENTRANCE("Drumroll.WAV");
  static final java.util.List<SoundSelection> PACK =
      java.util.List.of(ORDINARY, MY_FFA, SPLIT, TEAM_FFA, MEGA);
  final String file;

  SoundSelection(String file) {
    this.file = file;
  }
}
