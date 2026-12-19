# Raid Loot Announcer

A RuneLite plugin for loot room entrances, personal raid rewards and teammate purples. The detectors follow RuneLite’s Loot Tracker and published loot tables. None has been validated in a live raid. See [detection evidence and limitations](DETECTION.md).

## Add your own sound

1. Open the **purple chest** in RuneLite’s sidebar and click **Customize sounds…**.
2. Find the alert you want, such as **My mega-rare**. Click **Choose…** and open a WAV file. Any filename works, including `Big Win.wav`.
3. Wait for **Saved**, then click **Play** to hear it. Click **Done** when finished.

You can change just one alert. Pick the same file for several alerts or set all seven separately. The plugin copies your WAVs locally. If you used an earlier preview that stored absolute paths, reselect your custom sounds once. **Reset** clears one choice and brings back the linked pack sound or the built-in default. It never deletes your file.

Use a 16-bit PCM WAV up to 15 seconds and 10 MiB. For MP3 audio, export it as WAV in an audio editor. Changing the extension alone will fail. An invalid selection keeps your last setting.

**Hearing something different in a raid?** Check General → Loot mode for your purple alerts. Play previews the selected row directly. If you hear nothing, check master mute and master volume.

## Build and run

Use JDK 21. The included Gradle 8.14.3 wrapper compiles Java 11 bytecode against RuneLite 1.13.10. Dependency resolution requires network access on the first build.

```sh
./gradlew clean build check
./gradlew run
```

Windows users can run gradlew.bat. The second command launches a developer client with the plugin loaded. Find **Raid Loot Announcer** in the configuration list. The build JAR is a plugin library. Use the developer launcher for testing.

## Six recordings, seven triggers

On Windows extract the GitHub ZIP and open PowerShell in the folder with gradlew.bat. Run `.\gradlew.bat run` with JDK 21 installed. Open the chest sidebar. Choose FFA or Split under **General → Loot mode** or in the sidebar before raiding. The agreement controls both personal and teammate purples. Off (default) keeps your FFA purple sound and silences teammate reactions.

|Trigger|FFA|Split|
|---|---|---|
|Ordinary personal chest at or above the threshold|normalchest.wav|normalchest.wav|
|My purple|ffa_mypurple.wav|split_mypurple.wav|
|Teammate purple|ffa_teammatepurple.wav|split_teammatepurple.wav|
|My mega-rare|megarare.wav|megarare.wav|
|Loot room entrance|entrance.wav|entrance.wav|

## Loot room entrance

The original 1.72-second drumroll is on by default. Toggle it in **General → Loot room entrance**. In **Customize sounds…**, use **Play** to preview it or **Choose…** to replace it. Include `entrance.wav` in your pack to replace the drumroll.

In ToB, ToA and TFA the plugin must see you in the final encounter before you enter the vault. Logging in inside the vault skips the sound. In CoX the server completion message after Olm triggers the roll. It plays regardless of loot and adds nothing to reward statistics. Opening your chest still triggers eligible reward sounds. A long custom entrance WAV can delay queued alerts.

## Optional folder import

The six [original sounds](AUDIO_SOURCES.md) work without any setup. Only folder import requires specific filenames. For a ready-made pack, extract the folder outside the plugin project. Put the seven WAVs listed above directly inside that folder. Capitalization is ignored. You may omit `entrance.wav` to keep the default drumroll. Both Split alerts use the same built-in celebration, but you can replace them independently. Older five-file packs still work and share the Split sound.

1. In the chest sidebar click **Import sound pack…** and select the folder.
2. Wait for the import confirmation. The plugin rejects missing, unreadable, duplicate or invalid required files before changing settings. Unrelated files are ignored.
3. After import you can move the originals. Import again to pick up edits. Resetting or removing a pack leaves copies in the plugin data folder.
4. Choose **Change sound pack…** to switch folders or **Remove pack** to unlink the pack. Removing the pack keeps the files and individual sound choices intact.

Individual sound choices take priority over the pack, followed by bundled defaults. If a selected WAV later becomes unavailable, the plugin uses the bundled cue. To test the importer with generated sounds, select the extracted project's `src/main/resources/sounds` folder.

To test both personal reactions, change the agreement and click **Test my purple** each time. The teammate preview buttons work independently of the agreement. Master mute and enable still apply. Remove the pack and reset individual choices to hear the bundled clips.

Teammate alerts never change personal statistics or trigger your personal mega sound, even if a teammate receives a mega. Your own loot can still produce its usual alert. Use only recordings you have the right to use.

For live checks in each raid, verify a named teammate drop once in each mode, your own drop, a pet, a duplicate message, public chat imitating the announcement, and a solo run. Confirm no personal counters change for teammate alerts. Missing party information or unsupported message formats can suppress the reaction.

## Choose personal alerts

All four raids and all personal categories start enabled. The first matching row wins. Disabling a category silences its matching rewards. Removing an item from the mega list restores its normal classification.

|Priority|Trigger|Default sound|
|---|---|---|
|1 · Mega-rare|Twisted bow, Scythe of vitur, Tumeken’s shadow, Obligator in their own raids, or any configured extra item|megarare.wav|
|2 · Purple|Any remaining item from that raid’s unique drop table, regardless of price|Personal FFA or Split|
|3 · Ordinary|Complete GE estimate at least 1,000,000 GP by default|normalchest.wav|

Use **Mega-rare items** for individual switches and comma-separated positive, unnoted base item IDs. Additional IDs apply across raids and take precedence over individual switches. Malformed tokens are ignored. The ordinary minimum accepts 1 through 2,147,483,647 GP.

The detector merges canonically equivalent stacks and uses cached ItemManager GE prices, independent of Wiki price preferences. Item definitions stay on the client thread. Pricing uses no network waits. Checked long multiplication and addition protect against overflow. A missing, zero or failed price, including for untradeable extras, or overflow makes the entire estimate unknown. Unknown estimates contribute no GP or ordinary sound. Purple and mega alerts remain eligible.

## Audio and statistics

One master volume controls every raid, teammate sound and preview. Adjust it under **General** or with the linked sidebar slider. Previews respect master enable and mute, bypass reward filters and never affect statistics. RuneLite AudioPlayer handles playback. Muting clears pending sounds and lets the current clip finish. Alerts are spaced by clip duration, with room for five queued sounds. Excess requests are dropped with a warning.

Choose files in the chest sidebar. Use 16-bit PCM, mono or stereo, 8–96 kHz, at most 15 seconds and 10 MiB. Audio device support varies. Invalid files log a warning and fall back to the category’s bundled selection. Device failures are logged and skipped. RuneLite settings may sync filenames and content hashes. Import the WAVs on each computer. No remote sound downloads or reward uploads are implemented.

Session statistics count enabled raids’ confirmed rewards, fully priced ordinary GP (including below threshold) and sounds that started writing to the audio device. Muting suppresses sounds while totals continue. Turn off statistics to pause recording. Reset clears counters while retaining duplicate protection. Restarting RuneLite clears all in-memory state.

## Live validation required

Keep the reward screen open for two server ticks. A rapidly closed, partially collected or changing interface can cause missed or incomplete detection. Run each row solo where possible and in teams. Record client version, mode, interface and inventory IDs, observed stacks, GE estimate, selected sound and statistics change. Debug logging prints snapshot metadata locally. Validate legitimate drops as encountered. Never treat synthetic events as live evidence.

|Raid and modes|Ordinary checks|Personal unique and mega checks|Ownership and repeat checks|
|---|---|---|---|
|CoX normal and Challenge|Compare full Ancient chest with GE, including notes|Scroll → purple, bow → mega only. Check kit alongside a unique|Teammate bow gives no mega. Reopen, withdraw partially and reopen again|
|ToB normal and Hard|Verify personal Monumental chest and mapped region|Hilt → purple, uncharged scythe → mega only|Teammate purple gives no purple. Reopen and test lobby retrieval|
|ToA normal and Expert|Verify invocation level and personal chest, including an unpriced extra|Fang → purple, uncharged shadow → mega only|Observe teammate sarcophagus, reopen own chest and check rewards niche|
|TFA standard and any eligible variants|Compare Realm of Gratitude items and quantities|Horn → purple, uncharged Obligator → mega only. Check folio separately|Spectate and observe teammate unique. Reopen own chest. Leave before opening, retrieve through wheelbarrow, then reopen|

For each row, check silence under threshold, a single sound at equality, no second alert for a processed claim, and a new alert on the next run. Repeat with immediate banking, reconnect, hop and lobby re-entry. Check that unrelated instances do not rearm a prior claim. Verify the master switch, disabled raid, each category, all seven triggers, invalid file fallback, actual speaker output, volume, statistics reset and settings after restarting RuneLite. Confirm previews leave counters unchanged.

## Plugin Hub

The [original Plugin Hub submission](https://github.com/runelite/plugin-hub/pull/22631) has merged. This repository can contain newer changes than the installed Hub version.

## License

The original plugin code, icon, sound generator and six synthesized WAVs are available under the [BSD 2-Clause License](LICENSE). See [audio provenance](AUDIO_SOURCES.md) for details. Third-party tools and dependencies retain their respective licenses.
