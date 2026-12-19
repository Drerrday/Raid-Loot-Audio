# Audio provenance

All six bundled sound effects are original procedural compositions created for Raid Loot Announcer. The synthesis recipe in [tools/generate_sounds.py](tools/generate_sounds.py) uses oscillators, envelopes and seeded noise. It reads no recordings, samples, sound fonts or remote content. No downloaded music or social media recordings are included in the release snapshot.

|File|Cue|Duration|
|---|---|---|
|normalchest.wav|Hiccuping cash register|1.85 s|
|ffa_mypurple.wav|Spring-loaded crown|2.00 s|
|split_mypurple.wav|Two horns argue over an odd coin|2.72 s|
|split_teammatepurple.wav|Same celebration as split_mypurple.wav|2.72 s|
|ffa_teammatepurple.wav|Deflating duck|1.65 s|
|entrance.wav|Accelerating synthesized snare roll|1.72 s|
|megarare.wav|Royal fanfare with a squeaky interruption|4.22 s|

To regenerate the 44.1 kHz mono 16-bit PCM WAVs from source, run `python3 tools/generate_sounds.py` from the project root. This overwrites the seven bundled WAVs. Python is only used to regenerate assets. Normal plugin use requires no audio tools.

User-selected files are separate from the bundled assets. Obtain the necessary permissions before distributing a custom pack. This provenance record does not grant rights to third-party audio.
