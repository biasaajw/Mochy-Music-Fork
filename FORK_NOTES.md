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

## Patch 9 — Appearance settings one door, wallpaper everywhere, search & home polish

| Area | Change | Where |
|---|---|---|
| Search darkening | On the Search screen, tapping the search box now puts a soft dark wash (±45% black, a little stronger on a bright wallpaper) behind the typing area, and fades away when search closes. It follows the existing **Kontras otomatis** switch; no new toggle. Nothing shows while only browsing Search. | `SearchScreen.kt`, `AppSurface.kt` (`BackdropRuntime.searchScrim`) |
| Keterbacaan moved | The four readability cards (Ketebalan kartu & panel, Tampilkan wallpaper di, Gaya bilah bawah, Kontras otomatis) now sit right under **App background** inside Latar & panel, only while App background = Wallpaper. | `AppearanceStudioScreen.kt` → `StudioInCustomise.kt` (`StudioBackgroundSection`) |
| Panel opacity works in wallpaper mode | `Panel opacity` was overwritten by `Ketebalan kartu & panel` when a wallpaper was on. Now both multiply (floor 0.3), and `BackdropRuntime.panelFill` follows both. Library chips/tabs ("Semua", "Lokal & diunduh", …), card grid and pill, Settings bubbles/cards and recommendation cards use the same panel path. | `Theme.kt`, `AppSurface.kt`, `LibraryTabs.kt`, `MochySettingsScreen.kt`, `SettingsGridView.kt`, `SettingsRecommendations.kt` |
| Settings follows the wallpaper | Settings home, its sub-pages (opened from the grid or list) and Customisation use `BackdropRuntime.pageFill(..., AppPage.SETTINGS)` instead of hard-coded black, so "Tampilkan wallpaper di" → Setelan works. | `MochySettingsScreen.kt`, `NavigationBuilder.kt`, `GestureScreen.kt` |
| Appearance Studio inside Customisation | The Appearance Studio page is gone from Settings (grid card removed, search entries and the old route now open Customisation). Its controls live once, inside the right Customisation section: Font gets Text size & Interface size; Lengkungan sampul gets Corner roundness; Gaya pemutar gets Player background & Flagship background; Animasi gets High refresh rate; Animasi lirik gets Bloom, Soft light, Glow, Lyrics text size, Line spacing, Floating lyrics; Bottom bar gets Bottom bar glass. No duplicate toggles for settings Customisation already had. | `GestureScreen.kt`, `StudioInCustomise.kt`, `AppearanceStudioScreen.kt`, `NavigationBuilder.kt`, `SettingsCatalog.kt`, `SettingsGridView.kt` |
| Warna & tema group | New top section in Customisation: **Looks preset** (one switch per look, click to apply — dims while Editorial dan advance is on), **Performa** (three performance presets, same), and **Editorial dan advance** (dims while presets are in use; holds Latar warna advance, Latar panel advance, Navigasi ramping toggle, and the rest of the advanced controls). Each group has its own icon and the app's built-in open/close animation. Side is remembered (`appearanceSide`). | `StudioInCustomise.kt`, `AppearanceKeys.kt` |
| Distinct icons | Studio rows no longer all carry the same palette icon: each token picks its own icon (theme, blur, text, nav, animation, wallpaper, …). | `StudioInCustomise.kt` (`tokenIconRes`), `AppearanceStudioScreen.kt` |
| Live mini previews | Small animated wireframe previews drawn from code (30 dp, no image files) ride beside each studio row in Customisation; existing sections keep their own live previews. | `CustomiseMiniPreview.kt`, `StudioInCustomise.kt` |
| Language | The language picker left Appearance Studio and sits on the Settings front page ("App language" row opening the same language sheet). A small floating language pill sits on Home, Search and Library at three different spots and slides between them when switching tabs; tapping it opens the language sheet. | `MochySettingsScreen.kt`, `AppBehaviourSettingsScreen.kt` (`languageItem` now internal), `QuickLanguageSwitch.kt`, `MainActivity.kt` |
| Home banner join | Bottom of the Home hero now fades into the wallpaper (to transparent) instead of solid black when the wallpaper shows on Home; the top bar scrim is always a soft multi-step gradient (never a flat rectangle) with a lower resting floor, so no hard line while sitting still and no jump while scrolling. | `HeroCarousel.kt` (`HeroScrims`), `HomeScreen.kt` |

### Patch 9 test checklist

1. Wallpaper on → tap the Search box: typing area darkens and text is readable; close search: wash fades away. Turn Kontras otomatis off: no darkening.
2. Appearance Studio is gone from Settings (grid and list). Customisation now has Warna & tema, Latar & panel, Profil tampilan at the top, and detail / Undo / Redo / Reset controls under the search box. The old Appearance Studio link (settings search, old route) opens Customisation.
3. Warna & tema: open Looks preset → the look switches; pick one; open Editorial dan advance → Looks preset and Performa dim and cannot be picked; pick a preset again → Editorial dims.
4. Latar & panel: choose Wallpaper → the four readability cards appear right under App background (not at the top); choose None → they disappear.
5. In wallpaper mode drag Panel opacity and Ketebalan kartu & panel: library chips, Settings cards and bubbles respond to both.
6. Enable Setelan in "Tampilkan wallpaper di": Settings home and its pages show the wallpaper; uncheck: black again.
7. Home with wallpaper: no hard line between the banner and the list at rest, scrolling up/down stays smooth; without wallpaper the old black fade remains.
8. Language row on Settings front page opens the sheet; the quick language pill shows on Home / Search / Library in three different spots and slides to its new spot when switching tabs.
9. Customisation rows show a small animated preview beside them and distinct icons; check Font/Player/Animation/Lyrics/Bottom bar got the newly moved controls.

## Patch 10 — Looks one section, wallpaper editor, bar styles, player & lyrics fixes

| Area | Change | Where |
|---|---|---|
| Looks one section | Latar & panel and Warna & tema are now one **Looks** section in Customisation: Latar & panel first, then Warna & tema (Preset & looks, Performa, Editorial dan advance). Only one group stays open at a time. | `GestureScreen.kt` (LOOKS section), `StudioInCustomise.kt` (`StudioLooksSection`, `StudioGroupToggle` with animated open/close) |
| Removed toggles | Detail (Basic/Advanced/Expert), Dark mode, Hapus gambar wallpaper and the separate Profil tampilan page are gone. Undo / Redo / Reset are three icon buttons. | `StudioInCustomise.kt`, `StudioUi.kt`, `GestureScreen.kt` |
| Presets & looks | Built-in look presets are removed except **Mochy original**. Saved profiles are listed as preset toggles again; **Tambah preset sendiri** saves the current look with a name; Import profile file and Export profile move into Preset & looks; Manage saved presets opens rename/duplicate/export/delete. | `AppearancePresets.kt`, `StudioInCustomise.kt`, `AppearanceStudioScreen.kt` |
| Latar & panel work | Dim the background moved right under App background; gradient colours appear under App background when Gradient; Panel opacity (0–100%) replaces both old panel opacity and Ketebalan kartu & panel (0% shows the background, 100% solid), shown only for Gradient/Wallpaper; Pilih gambar wallpaper and Edit wallpaper appear only for Wallpaper; Tampilkan wallpaper di refuses to switch off the last remaining page. Kontras otomatis kept. | `StudioUi.kt` (`StudioBackdropCards`), `AppearanceExtras.kt`, `Theme.kt`, `AppSurface.kt` |
| Mochy & Audio Lab backgrounds | Mochy/Profile page and every Audio Lab page (Audio Lab, Audio FX, Audio Quality, Audio Pass) follow the wallpaper/gradient through `BackdropRuntime.pageFill` + `panelFill` instead of hard-coded black. Main groups in Customisation are slightly more solid than their rows. | `ProfileScreen.kt`, `AudioLabPage.kt`, `StudioInCustomise.kt` |
| Bottom bar style | **Ikut Sistem** or **Setelan Lainnya** with **Kaca** (VitroGlass 2.3 module bundled and installed on first launch), **Solid** (advanced panel colour), **Gradien** (app gradient colours/direction) and **Wallpaper** (the wallpaper picture). Applies to the tab bar and the mini player above it (`AppBarBackground`). | `AppBarBackground.kt`, `AppNavigation.kt`, `MorphingCover.kt`, `ModuleRegistry.kt` (`preinstallGlass`), `assets/packs/vitroglass.zip`, `StudioUi.kt` |
| Home | Top-left Mochy mark is now an animated button (Google-style coloured dots gathering into the mark) that switches between Indonesia and English on tap, shows the active code, and keeps the full language picker in Settings. The quick language pill from patch 9 is removed. Top bar overlay alpha now follows scroll from 0 (no threshold jump), and the hero scrim reads the wallpaper state in composition so the black band under the banner is gone. Home is covered black when Beranda is left out of the page picker. | `HomeLogoButton.kt`, `HomeScreen.kt`, `HeroCarousel.kt`, `MainActivity.kt`, `settings_language.xml` |
| Search scrim everywhere | The soft dark wash while typing is shared (`Modifier.searchScrim`) and now also sits on the results page, side pane, Settings search, Library search, AutoEq search and the search fields in the language, downloads, add music, playlist, artist and video sheets. | `SearchScrim.kt`, `OnlineSearchResult.kt`, `SearchSidePane.kt`, `MochySettingsScreen.kt`, `LibraryScaffold.kt`, `AutoEqTab.kt`, sheet files, `AppSurface.kt` (`searchScrim` no longer tied to the Search page) |
| Player & lyrics fixes | Flagship background now really changes the backdrop (ambient was forced on flagship in both portrait and landscape). Lyrics text size and line spacing settings now drive `LyricsGlowLine` and the lyrics screen (14–44 sp, 0.8–2×). Corner roundness is limited to 0–1 and covers have their own 0–45 slider. | `BottomSheetPlayer.kt`, `MorphingCover.kt`, `LyricsGlowLine.kt`, `LyricsScreen.kt`, `AppearanceExtras.kt`, `Theme.kt` |
| Wallpaper editor | New screen `wallpaper_editor` opened by Edit wallpaper: drag/pinch to pick the visible part, ratio (Free, Screen, 1:1, 4:3, 16:9, 9:16), blur, brightness, contrast, saturation, black & white, with a live preview before Apply. The app renders the saved crop and filter (`WallpaperRenderer`). | `WallpaperEditorScreen.kt`, `WallpaperRenderer.kt`, `AppBackdrop.kt`, `AppearanceKeys.kt`, `NavigationBuilder.kt` |
| Strings | New visible text for patch 10 added to existing `settings_language.xml` (both languages), no new language files. | `res/values/settings_language.xml`, `res/values-in/settings_language.xml` |

### Patch 10 test checklist (ringkas)

1. Penyesuaian → Looks: Latar & panel first, Warna & tema after; open one group, others close; Dim sits under App background; Panel opacity only for Gradient/Wallpaper; Pilih gambar & Edit wallpaper only for Wallpaper; gradient colours appear under App background for Gradient.
2. Remove Detail, Dark mode, Hapus gambar wallpaper; Undo/Redo/Reset are icons only.
3. Preset & looks: only Mochy original is built in; Tambah preset sendiri saves a named preset; it appears as a toggle; import/export/kelola dialogs work.
4. Tampilkan wallpaper di: turn three pages off, the fourth refuses to switch off; Beranda turns black when left out.
5. Home: top-left mark animates and toggles ID ↔ EN with code; no dark band under hero on wallpaper; smooth when scrolling back to top.
6. Search: dark wash stays while typing on result screen and in Settings/Library/sheets searches.
7. Player: Flagship background changes backdrop in portrait and landscape; Player background works on Turntable; lyrics text size and line spacing sliders change the lyrics.
8. Mochy page and Audio Lab pages show the wallpaper/gradient; Customisation main groups are more solid than rows.
9. Gaya bilah bawah: Ikut Sistem, then Setelan Lainnya → Kaca/Solid/Gradien/Wallpaper; nav bar and mini player both follow.
10. Wallpaper editor: pick image, open Edit wallpaper, zoom/pan, ratio, blur/filter, Apply → background shows the chosen crop in app.

## Patch 11 — Editor wallpaper rapi, kaca aman, logo beranimasi sendiri, terjemahan lanjutan

| Area | Change | Where |
|---|---|---|
| Bilah bawah & mini player di editor | Saat masuk Edit wallpaper, bilah bawah dan pemutar mini menyembunyi dengan animasi, lalu muncul lagi dengan animasi saat kembali ke Penyesuaian. | `MainActivity.kt` (hideBottomChrome + AnimatedVisibility), `WallpaperEditorScreen.kt` |
| Efek kaca | Gaya bilah Kaca kembali memakai efek kaca bawaan Mochy (bukan shader modul VitroGlass yang memicu force close). Saat Kaca dipilih, pengguna diberi tahu lewat pesan singkat. Modul VitroGlass yang dibundel dihapus supaya APK lebih ringan. | `AppBarBackground.kt`, `FrostedGlass.kt`, `StudioUi.kt`, `ModuleRegistry.kt`, `assets/packs/vitroglass.zip` dihapus |
| Logo pojok kiri atas | Beranimasi otomatis tiap ±5 detik (titik warna berkumpul membentuk logo) dan tetap beranimasi saat diketuk. Ketuk sekarang benar-benar mengganti bahasa Indonesia ↔ English; kode bahasa `in`/`id` dianggap Indonesia sehingga tidak lagi mengirim kode yang sama. | `HomeLogoButton.kt` |
| Performa & bersih-bersih | Warna sistem bilah di-cache (tidak dibuat ulang tiap komposisi), brush gradien di-cache, sisa aset/modul VitroGlass dan kode pemasangnya dihapus. | `AppBarBackground.kt`, `assets/packs/`, `moduleRegistry.kt` |
| Skrim pencarian | Layar hasil pencarian selalu memakai skrim gelap (bukan hanya saat mengetik). | `OnlineSearchResult.kt` |
| Latar Mochy Page | Wallpaper di belakang halaman Mochy diberi blur lembut 14 dp dan transisi fade + scale halus saat halaman dibuka. | `MochyPageBackdrop.kt`, `ProfileScreen.kt` |
| Skala sudut | Rentang Corner roundness dikembalikan ke 0–1.6 seperti sebelumnya. | `AppearanceExtras.kt`, `Theme.kt` |
| Gaya bilah wallpaper | Gaya Wallpaper kini transparan memakai latar yang sama dengan halaman, jadi gambar berlanjut mulus dari Beranda, Cari, Pustaka, Mochy ke bilah bawah dan pemutar mini. | `AppBarBackground.kt` |
| Terjemahan | Batch 2 bahasa Indonesia: content_screens_strings. | `values-in/content_screens_strings.xml` |

### Patch 11 — Kaca cair bawaan (tanpa pack Vitro)

Gaya Kaca sekarang memakai shader AGSL bawaan Mochy di `VitroChromeGlass.kt`: bentuk pil kaca dengan tepi melengkung, kabur halus, rim bercahaya, inner glow, dan sedikit penguatan warna mirip Vitro — tanpa modul atau pack. Di Android 13+ shader berjalan lewat RuntimeShader; di bawah itu otomatis memakai kaca bufet bawaan Mochy.

## Patch 11b — Koreksi Patch 11 (gaya bilah, kaca, sumber gambar, rasio, skrim)

Bagian ini memperbaiki lima hal dari Patch 11 di atas; yang bertentangan diganti oleh baris di sini.

| Area | Change | Where |
|---|---|---|
| Gaya bilah Wallpaper | Kembali ke gaya Patch 10: gambar wallpaper, crop dan filter yang sama dengan latar digambar di dalam bilah, ditambah blur ±9 dp di atas blur halaman dan tint 16% supaya tab tetap terbaca. Tidak lagi transparan. | `AppBarBackground.kt` (`WallpaperChrome`) |
| Gaya Kaca tanpa shader | Gaya Kaca tidak lagi memakai shader AGSL bawaan (`VitroChromeGlass.kt` dihapus): bilah memakai kaca bufet Mochy (`FrostedChromeGlass`, jalur `GlassPillBackground`) dengan sheen gradien tipis di tepi atas. `allowModuleGlass = false` memastikan gaya ini tidak pernah masuk jalur `ModuleChromeGlass`. | `AppBarBackground.kt`, `FrostedGlass.kt`, `VitroChromeGlass.kt` (dihapus) |
| Pengaman kaca | Sebelum bilah kaca digambar, penanda `glass_guard` ditulis; kalau app mati dan penanda masih ada saat start, gaya bilah dikembalikan ke Solid sekali dan pengguna diberi tahu lewat toast. Penanda dihapus setelah bilah bertahan 12 detik, jadi HP yang normal tidak pernah berubah setelannya. | `component/GlassGuard.kt` (baru), `App.kt` (`onCreate`) |
| Sumber gambar wallpaper | "Pilih gambar wallpaper" membuka sheet dua pilihan: **Galeri** (`PickVisualMedia`, photo picker) dan **File manager** (`OpenDocument("image/*")`). Keduanya disalin ke penyimpanan app (`AppWallpaper.save`), tidak minta izin, lalu langsung membuka Edit wallpaper. Gambar yang gagal dibaca memberi pesan. | `WallpaperPickerSheet.kt` (baru), `StudioInCustomise.kt`, `AppearanceStudioScreen.kt` (`setWallpaper(uri, onDone)`) |
| Rasio & crop editor | Bingkai mengikuti rasio jendela aplikasi (dibaca dari ukuran layar editor), bukan rasio gambar. `coverCrop()` menghitung potongan dengan rasio itu, `zoomOf()` membaca crop lama. Zoom 1×–3×, geser hanya pada sisi yang masih ada gambar; gambar yang sudah pas tidak bisa digeser. Preview memakai `aspectRatio(rasio aplikasi)` sehingga sama dengan hasil di app. Tombol rasio Free/1:1/4:3/16:9/9:16 diganti keterangan "Rasio aplikasi". | `WallpaperRenderer.kt` (`coverCrop`, `zoomOf`, `drawWallpaper`), `WallpaperEditorScreen.kt` |
| Data crop lama | `drawWallpaper()` memotong sisi sumber sampai rasionya sama dengan kotak tujuan, jadi crop lama yang rasionya meleset tidak lagi gepeng (di latar maupun di bilah) tanpa migrasi data. | `WallpaperRenderer.kt` |
| Skrim pencarian | Halaman hasil pencarian tidak lagi selalu gelap: skrim mengikuti fokus kolom cari (`searchActive`), jadi muncul saat diketuk untuk mengetik dan hilang saat fokus lepas. Layar Cari memakai `fieldFocused`, bukan status terbuka pencarian. | `OnlineSearchResult.kt`, `SearchScreen.kt` |
| Teks | Teks baru dua bahasa: `p11_we_ratio_app`, `p11_we_ratio_desc`, `p11_we_zoom_value`, `p11_we_hint_zoom`, `p11_wallpaper_pick_from`, `p11_wallpaper_gallery(_desc)`, `p11_wallpaper_files(_desc)`, `p11_wallpaper_set`, `p11_wallpaper_failed`, `p11_glass_off`. Keterangan gaya Kaca dan Wallpaper diperbarui (tidak lagi menyebut shader). | `res/values/settings_language.xml`, `res/values-in/settings_language.xml` |

### Patch 11b test checklist

1. Gaya bilah Wallpaper: gambar tampil di dalam bilah dan pemutar mini, blur halus, tab terbaca di wallpaper terang dan gelap.
2. Gaya Kaca: bilah dan pemutar mini buram dengan tepi atas bercahaya; tidak ada force close di Android 13 ke atas dan di bawahnya.
3. Matikan paksa app saat bilah Kaca tampil, buka lagi: bilah kembali Solid dengan satu pesan, lalu setelan bisa dicoba lagi.
4. Pilih gambar wallpaper: sheet menawarkan Galeri dan File manager; keduanya memasang gambar dan membuka editor.
5. Pilih file gambar rusak lewat File manager: pesan "tidak bisa dibuka", app tetap jalan.
6. Editor: foto lanskap dan potret tidak gepeng, tidak ada area kosong saat zoom paling kecil, geser berhenti di tepi, keterangan rasio sesuai layar HP.
7. Rotasi ponsel: wallpaper tetap mengisi layar tanpa gepeng.
8. Halaman hasil pencarian terang saat hanya melihat hasil; ketuk kolom cari → gelap; tutup keyboard → terang lagi.

## Patch 13 — Animasi yang bisa diatur, kaca lebih tipis, tombol editor wallpaper, perbaikan bahasa

Patch 13 menggabungkan tiga kiriman terpisah (13, 13(1), 13(3)) menjadi satu; berkas `.patch` yang dulu terunggah ke repo dihapus, karena itu berkas catatan, bukan kode.

| Area | Change | Where |
|---|---|---|
| Bilah menyusut saat digulir | Bilah bawah bawaan Mochy sekarang ikut mengecil saat halaman digulir ke bawah (tinggi 64 dp → 52 dp, sisi 24 dp → 40 dp) dan terbuka lagi begitu sampai atas. Sebelumnya ini hanya jalan pada bilah milik tema/look (module bar), bukan bilah bawaan. | `component/AppNavigation.kt` (`NavBarCompactHeight`, `NavBarCompactSide`, `animateDpAsState`), `MainActivity.kt` (`chromeScrollCollapse.enabled` juga saat tidak ada look), `ui/screens/HomeScreen.kt` (umpan delta `lazylistState`) |
| Blok beranda setelah rotasi | Saat ponsel diputar, blok beranda masuk satu per satu, 45 ms antar blok; pembukaan app pertama tetap memakai animasi peluncuran yang lama. | `ui/launch/RotateRise.kt` (baru, `Modifier.rotateRise(order)`), dipakai di `HomeScreen.kt` |
| Semua animasi baru ikut setelan | Tidak ada setelan baru: saklar Animasi di Penyesuaian → Animasi mematikan bilah menyusut dan rotasi-rise sepenuhnya, dan slider 0,5×–2× memperlambat/mempercepat pegas serta jeda antar blok. Jalurnya `AppMotion.durationScale` yang sudah dipakai seluruh app. | `AppNavigation.kt` (`AppMotion.enabled`), `RotateRise.kt` (jeda dikali `durationScale.scaleFactor`) |
| Kepekatan kaca bilah | Penggeser baru "Kepekatan kaca" 35–100% (bawaannya 100%, sama seperti sebelumnya). Muncul di kartu gaya bilah bawah saat gayanya Kaca; mengalikan alpha tint kaca, jadi bilah bawah, pemutar mini dan bilah atas player ikut berubah. Sebelumnya tekstur Rambut/Kilau/Satin hanya mengubah garis tepi, tidak mengubah kepekatan. | `FrostedGlass.kt` (`FrostTintAlpha * density`), `constants/AppearanceKeys.kt` (`GlassDensityKey`), `ui/screens/settings/appearance/StudioUi.kt` |
| Bagian gambar per bilah | Kartu ini sebelumnya tetap tampil di gaya bilah apa pun padahal hanya gaya Wallpaper yang menggambar gambarnya; sekarang ada catatan di kartunya saat gaya bukan Wallpaper, jadi tidak terlihat seperti kontrol rusak. | `WallpaperBarsCard.kt` (`barStyle`), `StudioInCustomise.kt` (mengoper gaya) |
| Tap grup Penyesuaian | Tap di mana pun dalam grup "Latar & panel" dulu ikut menutup grupnya, sehingga kontrol di dalamnya terasa tidak bisa diketuk. Sekarang hanya header grup yang membuka/menutup. | `StudioInCustomise.kt` (`StudioGroupToggle`) |
| Tombol editor wallpaper | "Batal" dan "Terapkan" pindah dari tombol teks kecil di kanan atas header ke bar aksi tetap di bawah editor: Terapkan terisi penuh, Batal bergaris, tidak ikut tergulir. | `WallpaperEditorScreen.kt` |
| Pemilih bahasa | Judul, keterangan, kolom cari, tombol Tutup dan entri "Ikuti bahasa perangkat" sekarang dari file bahasa; di mode English pemilih bahasa tidak lagi berbahasa Indonesia. | `LanguagePicker.kt`, string `p13_language_*`, `app_language_search`, `close` |
| Teks yang masih di kode | Blok pencarian/editorial modul dan dua label sinkron YouTube pindah ke file bahasa dua bahasa. Delapan kunci yatim di `values-in/app_language.xml` dihapus, dan `settings_now_playing` (satu-satunya teks yang belum punya versi Indonesia) ditambahkan. | `ModulePageEditorialBlocks.kt`, `importer/YouTubeSyncManager.kt`, `res/values/strings.xml`, `res/values-in/strings.xml`, `res/values-in/app_language.xml` |

### Patch 13 test checklist

1. Beranda: gulir ke bawah, bilah bawah mengecil; kembali ke atas, bilah terbuka lagi.
2. Putar ponsel di beranda: blok masuk berurutan, bukan serentak.
3. Penyesuaian → Animasi: matikan saklar, ulangi nomor 1 dan 2 — tidak ada animasi sama sekali. Slider 0,5× dan 2×: kecepatan berbeda jelas.
4. Gaya bilah Kaca → kartu bilah bawah: penggeser "Kepekatan kaca" muncul; geser ke 35%, bilah dan pemutar mini lebih bening.
5. Gaya bilah Solid/Gradien/Wallpaper: penggeser kepekatan tidak muncul; kartu bagian gambar per bilah menampilkan catatan bahwa hanya gaya Wallpaper yang memakai gambar.
6. Ketuk di dalam grup "Latar & panel" (bukan header): grup tidak menutup.
7. Editor wallpaper: bar bawah selalu menampilkan Batal dan Terapkan walaupun daftar penggeser digulir.
8. Setel bahasa app ke English: pemilih bahasa berbahasa Inggris; "Now playing" berbahasa Indonesia saat app berbahasa Indonesia.
