# Fork notes (AI-assisted changes)

Mochy credit and AGENTS.md stay as upstream. These notes list what this fork changed so each piece can be tested on its own.

## What was added

| Area | Change | Where |
|---|---|---|
| Play alongside other apps | Off: the song pauses whenever another app makes any sound (short ones too) and carries on after. On: both play and a slider (20-80%) sets how loud the song stays while another app is heard. Other apps are found by counting what plays on the phone, measured from the moment the song starts, so it is best effort. | `PlaybackSettingsScreen.kt`, `MusicService.kt` (`checkOtherAudio`, `handleAudioFocusChange`) |
| Download network | Settings > App behaviour > Network: "Download only on Wi-Fi" or "Download only on mobile data"; both off = any connection. | `AppBehaviourSettingsScreen.kt`, `DownloadUtil.kt` |
| Lyrics romanization | Arabic, Greek, Thai and Bengali, each with its own on/off key. Arabic and Thai are reading aids (short vowels are guessed or left out). | `LyricsUtils.kt`, `LyricsReadings.kt` |
| Settings-only backup | Storage > "Moving to a new phone": export settings to a small json file and import it with a choice of groups (audio, downloads, lyrics, other). It is not the same as export/import of all user data (that one is a full zip with library, history and downloads). Logins and API keys never go in. | `SettingsBackup.kt`, `SettingsBackupSection.kt`, `TransferSection.kt` |
| Cantonese (Jyutping) | Settings > App behaviour > Lyrics: "Chinese lyrics in Jyutping" reads Chinese lyrics the Cantonese way, one reading per character from Rime Cantonese (CC BY 4.0, credited in the app's notices). Off = pinyin as before. | `LyricsUtils.kt` (`hanReading`), `LyricsReadings.kt`, `app/src/main/resources/jyutping.tsv` |
| Convert on export | Storage > export downloads: choose AAC (M4A), MP3 or FLAC, a bitrate for AAC/MP3 and a sample rate (original, 44.1 or 48 kHz). A song that fails to convert is exported as it is. Adds the FFmpeg Kit library (LGPL-3.0), which makes the APK noticeably bigger. | `AudioConverter.kt`, `DownloadExporter.kt`, `ExportDownloadsSheet.kt`, `libs.versions.toml` |
| Appearance Studio | Settings > Appearance Studio. Six looks and three performance modes, every look setting grouped (theme & colors, player & layout, shapes, effects & animation, lyrics, gestures) at Basic / Advanced / Expert detail, Undo / Redo (merged while a slider moves), Apply / Discard, saved profiles (save, duplicate, rename, delete) and import/export of a profile as json. It only reads and writes the settings the app already has (through the validated settings list look modules use), so nothing of the old design changes. | `ui/screens/settings/appearance/*`, `NavigationBuilder.kt`, `SettingsCatalog.kt` |
| New look settings (patch 6) | Settings home now has an **Appearance Studio** tile under Customisation. New settings that did not exist before, all read in `MochyTheme` so they reach every screen: Colors (Mochy / System Material You on Android 12+ / Custom with accent, secondary, background, cards and text colors), text size, interface size, corner roundness (every corner drawn through mochy's own corner helper, 220 files, plus material's), app background (gradient, or a picture you pick, with dimming), panel opacity. Six more looks use them. | `MochyTheme` in `Theme.kt`, `AppBackdrop.kt`, `ThemedShapes.kt`, `AppearanceKeys.kt`, `AppearanceExtras.kt`, `SettingsGridView.kt` |

## Already in Mochy (not changed)

Provider modules and their order, download location pickers (phone, memory card, folder) and export to a folder, full-library backup zip, Japanese/Korean/Chinese/Hindi/Punjabi/Cyrillic romanization, lyrics translation.

## Not done yet

- Choosing codec, bitrate or sample rate for **streaming**: streams are resolved by the catalog backend and the providers (`CatalogBackend.resolveAudioStream`), which only take a quality name. Conversion on export is what covers advanced file output.
- "Ask every time" download rule and the two-mode download screen (a redesign).
- Saving a copy to a chosen folder automatically after each download (the folder is not remembered anywhere yet).
- Appearance Studio, still to do: a preview pane that draws components with unsaved values (today the preview is the app itself, changing live, with Discard to go back), thumbnails for looks, a real light theme (the app is dark only on purpose, large parts hardcode white text), mini player options (the keys for them exist but nothing reads them), per-component shapes, and fonts inside the studio (the font picker still lives in Customisation). Screens that paint their own solid black (some pages and sheets) stay black over a gradient or wallpaper.

## Test checklist

1. Play alongside OFF: play a song, trigger a notification sound from another app. The song pauses and resumes after.
2. Play alongside ON: set the slider to 30%, play a song, start a video or a navigation voice in another app. The song gets quieter and returns when it stops. During a crossfade the volume must not dip.
3. Download network: choose Wi-Fi only, turn Wi-Fi off, start a download (it waits), turn Wi-Fi on (it continues). Repeat with mobile data only (waits on Wi-Fi, runs on mobile data). Offline mode must still hold downloads.
4. Romanization: open a song with Arabic, Greek, Thai or Bengali lyrics with romanization on.
5. Settings-only backup: export, change a few settings, import and restore only one group.
6. Cantonese: turn on "Chinese lyrics in Jyutping", open a Chinese song with romanization on: readings like nei5 hou2 instead of ni hao. Off again: pinyin.
7. Convert on export: export a few downloads as MP3, then as FLAC and AAC; check the files play, have title/artist, and that a song which cannot convert still comes out in its original format.
8. Check the APK size and that the app starts on a phone with a 32-bit processor if you have one.
9. Appearance Studio: open it from Settings. Apply a look and check the app changes right away; press Undo (one step takes the whole look back) and Redo; drag a slider and press Undo once.
10. Press Discard after a few changes: the look from when you opened the page comes back. Change something, leave the page without applying, open it again: it asks to keep or go back.
11. Save a profile, change things, apply the profile again, then duplicate, rename, export to a file, delete it and import the file back.
12. Switch Basic / Advanced / Expert and check the lists grow; in Expert each row shows its id and range.

13. Settings home: the Appearance Studio tile sits right under Customisation.
14. Studio > Colors: set Custom and change the five colors; the whole app follows. Set it to System on Android 12+ and the wallpaper colors take over.
15. Text size and Interface size sliders: everything scales; check nothing overflows at 1.3x text and 1.15x interface.
16. Corner roundness: 0 squares the cards and buttons (circles stay round), 1.6 rounds them more.
17. App background: Gradient shows behind the screens; Wallpaper > Choose a picture; drag Dim and Panel opacity. Note which screens stay solid black.
