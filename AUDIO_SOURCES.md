# Audio provenance

All six bundled sound effects are original procedural compositions created for Raid Loot Announcer. The synthesis recipe in [tools/generate_sounds.py](tools/generate_sounds.py) uses oscillators, envelopes and seeded noise. It reads no recordings, samples, sound fonts or remote content. No downloaded music or social media recordings are included in the release snapshot.

|File|Cue|Duration|
|---|---|---|
|1mPlus.WAV|Hiccuping cash register|1.85 s|
|FFA_MyPurple.WAV|Spring-loaded crown|2.00 s|
|Split_MyPurple.WAV|Two horns argue over an odd coin|2.72 s|
|teammate_ffa.WAV|Deflating duck|1.65 s|
|Drumroll.WAV|Accelerating synthesized snare roll|1.72 s|
|MegaRare.WAV|Royal fanfare with a squeaky interruption|4.22 s|

To regenerate the 44.1 kHz mono 16-bit PCM WAVs from source, run `python3 tools/generate_sounds.py` from the project root. This overwrites the six bundled WAVs. Python is only used to regenerate assets. Normal plugin use requires no audio tools.

User-selected files are separate from the bundled assets. Obtain the necessary permissions before distributing a custom pack. This provenance record does not grant rights to third-party audio.
