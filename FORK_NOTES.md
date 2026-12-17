# Fork notes (AI-assisted changes)

Mochy credit and AGENTS.md stay as upstream. These notes list what this fork changed so each piece can be tested on its own.

## What was added

| Area | Change | Where |
|---|---|---|
| Play alongside other apps | Off: the song pauses whenever another app makes any sound (short ones too) and carries on after. On: both play and a slider (20-80%) sets how loud the song stays while another app is heard. Other apps are found by counting what plays on the phone, measured from the moment the song starts, so it is best effort. | `PlaybackSettingsScreen.kt`, `MusicService.kt` (`checkOtherAudio`, `handleAudioFocusChange`) |
| Download network | Settings > App behaviour > Network: "Download only on Wi-Fi" or "Download only on mobile data"; both off = any connection. | `AppBehaviourSettingsScreen.kt`, `DownloadUtil.kt` |
| Lyrics romanization | Arabic, Greek, Thai and Bengali, each with its own on/off key. Arabic and Thai are reading aids (short vowels are guessed or left out). | `LyricsUtils.kt`, `LyricsReadings.kt` |
| Settings-only backup | Storage > "Moving to a new phone": export settings to a small json file and import it with a choice of groups (audio, downloads, lyrics, other). It is not the same as export/import of all user data (that one is a full zip with library, history and downloads). Logins and API keys never go in. | `SettingsBackup.kt`, `SettingsBackupSection.kt`, `TransferSection.kt` |

## Already in Mochy (not changed)

Provider modules and their order, download location pickers (phone, memory card, folder) and export to a folder, full-library backup zip, Japanese/Korean/Chinese/Hindi/Punjabi/Cyrillic romanization, lyrics translation.

## Not done yet

- Advanced quality (pick FLAC/MP3, kbps, sample rate across providers): YouTube formats are chosen inside an outside library.
- Converting downloads to MP3/AAC/FLAC: needs an audio encoder (Android has none for MP3).
- "Ask every time" download rule (Media3 already shows a "waiting for network" notice while a rule holds downloads).
- Saving a copy to a chosen folder automatically after each download (the folder is not remembered anywhere yet).
- Cantonese (Jyutping) romanization.

## Test checklist

1. Play alongside OFF: play a song, trigger a notification sound from another app. The song pauses and resumes after.
2. Play alongside ON: set the slider to 30%, play a song, start a video or a navigation voice in another app. The song gets quieter and returns when it stops. During a crossfade the volume must not dip.
3. Download network: choose Wi-Fi only, turn Wi-Fi off, start a download (it waits), turn Wi-Fi on (it continues). Repeat with mobile data only (waits on Wi-Fi, runs on mobile data). Offline mode must still hold downloads.
4. Romanization: open a song with Arabic, Greek, Thai or Bengali lyrics with romanization on.
5. Settings-only backup: export, change a few settings, import and restore only one group.
