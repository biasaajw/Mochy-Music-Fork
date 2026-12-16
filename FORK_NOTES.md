# Fork notes (AI-assisted changes)

Mochy credit and AGENTS.md stay as upstream. These notes list what this fork changed so each piece can be tested on its own.

## What was added

| Area | Change | Where |
|---|---|---|
| Volume ducking | On/off switch, plus a gentle option (half volume instead of a fifth). Calls still pause the song. | `PlaybackSettingsScreen.kt`, `MusicService.kt` (`autoDuck`, `duckFactor`) |
| Download network | "Download only on Wi-Fi": downloads wait for an unmetered network. | `DownloadUtil.kt` (Requirements), switch in `SettingsBackupSection.kt` |
| Lyrics romanization | Arabic, Greek, Thai and Bengali, each with its own on/off key. Arabic and Thai are reading aids (short vowels are guessed or left out). | `LyricsUtils.kt`, `LyricsReadings.kt` |
| Settings backup | Export settings to a small json file, import it with a choice of groups (audio, downloads, lyrics, other). Logins and API keys never go in. | `SettingsBackup.kt`, `SettingsBackupSection.kt` |
| Quick profiles | Battery saver, High quality, Offline friendly: set stream quality, download quality and Wi-Fi rule in one tap. | `SettingsBackupSection.kt` |

## Already in Mochy (not changed)

Provider modules and their order, download location pickers (phone, memory card, folder) and export to a folder, full-library backup zip, Japanese/Korean/Chinese/Hindi/Punjabi/Cyrillic romanization, lyrics translation.

## Not done yet

- Advanced quality (pick FLAC/MP3, kbps, sample rate across providers): YouTube formats are chosen inside an outside library.
- Converting downloads to MP3/AAC/FLAC: needs an audio encoder (Android has none for MP3).
- "Mobile data only" and "ask every time" download rules.
- Cantonese (Jyutping) romanization.

## Test checklist

1. Ducking: play a song, trigger a notification sound, check the volume drops and comes back. Turn the switch off and repeat.
2. Wi-Fi only: turn on, switch off Wi-Fi, start a download (it must wait), switch Wi-Fi on (it must continue).
3. Romanization: open a song with Arabic, Greek, Thai or Bengali lyrics with romanization on.
4. Settings backup: export, change a few settings, import and restore only one group.
5. Profiles: apply one and check the quality settings changed.
