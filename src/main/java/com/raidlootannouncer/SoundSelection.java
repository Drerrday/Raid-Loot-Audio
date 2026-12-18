package com.raidlootannouncer;

enum SoundSelection {
  ORDINARY("1mPlus.WAV"),
  MY_FFA("FFA_MyPurple.WAV"),
  SPLIT("Split_MyPurple.WAV"),
  TEAM_FFA("teammate_ffa.WAV"),
  MEGA("MegaRare.WAV");
  final String file;

  SoundSelection(String file) {
    this.file = file;
  }
}
