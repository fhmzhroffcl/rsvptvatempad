![RSVP TemPad](docs/brand/social-preview.png)

# TemPad RSVP

TVA TemPad reading software for Xteink e-ink hardware: an Android app for the S4, and TemPad OS firmware for the X3, X4, X4 Classic, and X4 Pro.

[![XTEINK S4](https://img.shields.io/badge/XTEINK%20S4-Android%20APK-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Xteink X3](https://img.shields.io/badge/Xteink%20X3-TemPad%20OS-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Xteink X4](https://img.shields.io/badge/Xteink%20X4-TemPad%20OS-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![X4 Classic](https://img.shields.io/badge/X4%20Classic-TemPad%20OS-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![X4 Pro](https://img.shields.io/badge/X4%20Pro-TemPad%20OS-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![ESP32-C3](https://img.shields.io/badge/ESP32--C3-X3%20%2F%20X4-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![ESP32-S3](https://img.shields.io/badge/ESP32--S3-X4%20Classic%20%2F%20Pro-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![CrossPoint 2.1.0](https://img.shields.io/badge/CrossPoint-2.1.0-black)](https://github.com/crosspoint-reader/crosspoint-reader)
[![KOReader sync](https://img.shields.io/badge/KOReader-progress%20sync-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Buttons and touch](https://img.shields.io/badge/input-buttons%20%2B%20touch-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![EN/BM](https://img.shields.io/badge/language-EN%2FBM-black)](https://github.com/fhmzhroffcl/rsvptvatempad)

Built by [wartaai.com](https://wartaai.com). Source: [github.com/fhmzhroffcl/rsvptvatempad](https://github.com/fhmzhroffcl/rsvptvatempad).

The ESP32 firmware is based on [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) 2.1.0 (MIT). The combined firmware image is GPLv3 because it includes wolfSSL. See `firmware/LICENSE` and `firmware/licenses/`.

## Devices

| Device | Software | Input |
| --- | --- | --- |
| XTEINK S4 | Android APK | Touch |
| Xteink X3 | TemPad OS | Buttons |
| Xteink X4 | TemPad OS | Buttons |
| X4 Classic | TemPad OS | Buttons |
| X4 Pro | TemPad OS | Buttons + touch |

S4 is landscape 800×480 on RK3326. X3 is ESP32-C3, 528×792 portrait. X4 is ESP32-C3, 480×800 portrait. X4 Classic and X4 Pro are ESP32-S3. X3 and X4 share one C3 image and detect the panel at boot.

---

## Android (XTEINK S4)

Offline RSVP reader for the **XTEINK S4** e-ink terminal, styled as a TVA TemPad.

[![Android 11 Go 32-bit](https://img.shields.io/badge/Android%2011%20Go-32--bit-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![XTEINK S4 800x480](https://img.shields.io/badge/XTEINK%20S4-800%C3%97480-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Zero .so](https://img.shields.io/badge/native%20libs-zero%20.so-black)](https://github.com/fhmzhroffcl/rsvptvatempad)

- Package: `com.tempadrsvp.eink`
- Target: 32-bit Android 11 Go (API 30), `minSdk 26`, landscape 800×480
- Hardware: XTEINK S4 · Rockchip RK3326 · 219 PPI e-ink
- No native `.so` libraries

### Screenshots

![Archive home](docs/screenshots/tempad-home-800x480.png)

![RSVP reader](docs/screenshots/tempad-reader-800x480.png)

![TVA TemPad simulation](docs/screenshots/tempad-tva-sim-800x480.png)

![TVA search](docs/screenshots/tempad-tva-search-800x480.png)

![TVA monitor](docs/screenshots/tempad-tva-monitor-800x480.png)

![Incursion alert](docs/screenshots/tempad-tva-alert-800x480.png)

![Incursion collision](docs/screenshots/tempad-tva-incursion-800x480.png)

![Earth lineup](docs/screenshots/tempad-tva-lineup-800x480.png)

![Time Door timeline](docs/screenshots/tempad-tva-timeline-800x480.png)

![Time Door, selected branch](docs/screenshots/tempad-tva-timeline-selected-800x480.png)

![Pruned Earth archive](docs/screenshots/tempad-tva-archive-800x480.png)

![O.B. guidebook](docs/screenshots/tempad-tva-guidebook-800x480.png)

![Bookmarks](docs/screenshots/tempad-bookmarks-800x480.png)

![Bookmarks, empty](docs/screenshots/tempad-bookmarks-empty-800x480.png)

![Bookmarks, Bahasa Melayu](docs/screenshots/tempad-bookmarks-bm-800x480.png)

![Chapters](docs/screenshots/tempad-chapters-800x480.png)

![Splash, settled on the Direction A lockup](docs/screenshots/tempad-splash-800x480.png)

![Book loading, Direction A](docs/screenshots/tempad-loading-800x480.png)

### Features

- **Archive / Arkib** is the default screen after splash. Book covers load from `/storage/emulated/0/Books`.
- Five-button terminal bar: **TVA / PVM**, **ARCHIVE / ARKIB**, **IMPORT / MUAT**, **RESUME / SAMBUNG**, **SET / TETAPAN**.
- Dedicated **PREV / NEXT** pagination (`SEBELUM` / `SETERUS`) with `PAGE n / n`.
- Instant **EN / BM** toggle on the header, Settings, and onboarding. Bahasa Melayu uses PVM, Garis Masa Suci, Pangkas, and the rest of the terminal copy.
- Horizontal e-ink RSVP with ORP, Center, Bionic, and Context modes, phrase chunking, WPM 100–900, and a scrubbable Sacred Timeline that prunes finished pages.
- Library list shows a large cover, title, and author on each row. New books fetch a published cover (Open Library, then Google Books), then a 1-bit TVA case-file frame. Settings can change the dither style. Long-press a book for **FIND ANOTHER COVER**, **USE EMBEDDED**, or **KEEP ORIGINAL COVER**. Titles matching Dark Reign keep the original cover.
- Reader and Home controls use the official RSVP TemPad vector icons, tinted black or white, on the hairline command strips.
- Splash and book loading step through the three 1-bit logo directions (branching thread, time loop, word stream) at 400ms, then the splash settles on the Direction A lockup.
- **TVA TemPad Simulation**: named Earths with a swipeable 1-bit globe, MCU / COMICS / PRUNED filters with counts, a live Chronomonitor, an event-driven incursion badge, a branching Time Door, readable Archive case files, and the O.B. guidebook. **BACK TO REALITY** leaves TVA mode. The Time Door opens as a stepped portal, grows branches, and can travel or prune a selected Earth.
- **Bookmarks**: Mark and the old single bookmark were the same control, so they are one **BOOKMARKS / PENANDA** feature. Tap the bookmark button to save the current word, chapter, percent, snippet, and time. Long-press that button, or long-press volume/page down, to open the list. Jump, rename, and delete. Long-press a book in the Archive for the same list. An older single bookmark is migrated into the list.
- **Chapters**: tap **CHAP** for contents from the EPUB TOC/nav, PDF outline, or TXT headings, with spine, page-range, and percent fallbacks. The reader HUD shows the current chapter. Previous and next chapter are on the contents screen.
- Framed book-loading overlay with calibrating, extracting, and indexing steps.
- First-run onboarding, plus **RUN ONBOARDING / ULANG PANDUAN MULA** in Settings.
- Static TVA splash, then a 1-bit stepped boot sequence on onboarding. The reader itself stays animation-free.
- Settings **ABOUT / PERIHAL**: TemPad RSVP v5.2.3, hardware line, repository, and credits. Incursion frequency is Off / Calm / Normal / Chaos, default Calm.

### Tech stack

- Kotlin, Android Views, Canvas drawing
- KOReader-compatible Books folder and Rockchip e-ink refresh hooks
- PDFBox-Android and `PdfRenderer` for PDF text and covers
- Jsoup EPUB spine extraction
- Spritz-style ORP focal alignment
- SharedPreferences for reading position, settings, language, and per-book bookmark lists
- Earth source notes: `docs/earths.md`

### Build

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Sideload

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On first launch, grant storage access so the terminal can scan `/storage/emulated/0/Books`. Copy EPUB, PDF, or TXT files into that folder, or use **IMPORT** to browse device folders or paste text.

### Controls

- Home: tap a row to open. Long-press a row for bookmarks, chapters, and cover options. **RESUME** returns to the last book. Edge taps and **PREV / NEXT** page the shelf.
- Reader: play / pause, slower / faster, back one word, chapter, bookmark, mode badge, ghost clear, and settings.
- Tap the center viewport to play or pause. Left / right taps jump by the Settings jump size.
- Drag the Sacred Timeline to scrub. Playback pauses while dragging and the position saves on release.
- Volume and page keys follow the mapping in Settings.

---

## TemPad OS ESP32 firmware (X3 / X4 / X4 Classic / X4 Pro)

CrossPoint-based TemPad OS for non-Android Xteink readers. It keeps CrossPoint’s reader, library, Wi-Fi / Calibre / OPDS transfer, KOReader progress sync, BLE page turner, and OTA path, then adds the TVA TemPad shell and apps.

Verified builds:

- **X3 / X4** (`default`, `x3`, `x4`): `firmware.bin` 5,477,776 bytes on `x3` and `x4` (5,477,840 on `default`). RAM 20.9% (68,576 / 327,680). Flash 83.4%.
- **X4 Classic** (`x4c`): `firmware.bin` 5,355,312 bytes. RAM 34.7% (113,652 / 327,680). Flash 81.6%.
- **X4 Pro** (`x4pro`): `firmware.bin` 5,377,888 bytes. RAM 34.7% (113,804 / 327,680). Flash 82.0%.

### Firmware screenshots

These frames are host framebuffer dumps of the firmware draw code, using the built-in e-ink fonts. X4 and X4 Pro frames are 480×800. X3 frames are 528×792.

Boot splash, Direction A, then B, then C:

![Boot Direction A, branching thread](docs/screenshots/firmware/boot-a-x4-480x800.png)

![Boot Direction B, time loop](docs/screenshots/firmware/boot-b-x4-480x800.png)

![Boot Direction C, word stream](docs/screenshots/firmware/boot-c-x4-480x800.png)

![Boot splash stepping through Directions A, B, and C](docs/screenshots/firmware/boot-abc-x4-480x800.gif)

TemPad OS home on X4, with KOReader progress sync in the menu:

![TemPad OS home on X4](docs/screenshots/firmware/home-x4-480x800.png)

Same home menu on X3:

![TemPad OS home on X3](docs/screenshots/firmware/home-x3-528x792.png)

X4 Pro touch home, with tap hints:

![TemPad OS home on X4 Pro](docs/screenshots/firmware/home-x4pro-touch-480x800.png)

RSVP book list:

![RSVP book list](docs/screenshots/firmware/library-x4-480x800.png)

RSVP reader with ORP ticks and the Sacred Timeline, X4 and X3:

![RSVP reader on X4](docs/screenshots/firmware/rsvp-x4-480x800.png)

![RSVP reader on X3](docs/screenshots/firmware/rsvp-x3-528x792.png)

TVA TemPad monitor, with the Select Program list, Earth details, and the dithered wireframe globe:

![TVA TemPad monitor](docs/screenshots/firmware/tva-monitor-x4-480x800.png)

![TVA TemPad monitor on X3](docs/screenshots/firmware/tva-monitor-x3-528x792.png)

Searching and downloading:

![Searching](docs/screenshots/firmware/tva-search-x4-480x800.png)

![Downloading](docs/screenshots/firmware/tva-download-x4-480x800.png)

Incursion alert, then the two-Earth collision view:

![Incursion alert](docs/screenshots/firmware/tva-alert-x4-480x800.png)

![Incursion collision](docs/screenshots/firmware/tva-incursion-x4-480x800.png)

Earth lineup, pruned archive, identity card, and Chronomonitor:

![Earth lineup](docs/screenshots/firmware/tva-lineup-x4-480x800.png)

![Pruned Earth archive](docs/screenshots/firmware/tva-archive-x4-480x800.png)

![Confirm Identity](docs/screenshots/firmware/tva-identity-x4-480x800.png)

![Chronomonitor Redline Imminent](docs/screenshots/firmware/tva-chrono-x4-480x800.png)

Time Door, a branching Sacred Timeline from the trunk at the bottom:

![Time Door branching timeline](docs/screenshots/firmware/tva-timeline-x4-480x800.png)

![Time Door on X3](docs/screenshots/firmware/tva-timeline-x3-528x792.png)

![O.B. Guidebook](docs/screenshots/firmware/guidebook-x4-480x800.png)

Reader bookmarks, chapters, and the page-reader HUD:

![Bookmarks](docs/screenshots/firmware/bookmarks-x4-480x800.png)

![Chapters](docs/screenshots/firmware/chapters-x4-480x800.png)

![Reader HUD](docs/screenshots/firmware/reader-hud-x4-480x800.png)

![Reading telemetry and 7-day chart](docs/screenshots/firmware/telemetry-x4-480x800.png)

![Focus timer](docs/screenshots/firmware/focus-timer-x4-480x800.png)

![Word sprint](docs/screenshots/firmware/word-sprint-x4-480x800.png)

Settings, English and Bahasa Melayu:

![TemPad settings in English](docs/screenshots/firmware/settings-x4-480x800.png)

![Tetapan TemPad in Bahasa Melayu](docs/screenshots/firmware/settings-bm-x4-480x800.png)

Regenerate the frames with `firmware/tools/host_screenshot/build.sh`.

### Firmware features

- Full CrossPoint ebook reader for EPUB, TXT, Markdown, and XTC, plus library, file browser, Wi-Fi transfer, OPDS, Calibre, BLE page turner, and OTA.
- **KOReader progress sync** from the TemPad OS menu and from the reader menu.
- Boot splash steps Direction A (branching thread) → B (time loop) → C (word stream), then settles on Direction A. Sleep/standby uses the 1-bit mark and wordmark.
- TemPad TVA chrome on home, menus, the RSVP reader, and the page-reader HUD: 1-bit grid paper, hairline rules, inverted selection, date footer, and the TVA mark. No orange, gradients, glows, or Miss Minutes.
- TVA monitor: Select Program, the 52 sourced realities in `docs/earths.md`, MCU / COMICS / PRUNED filters, button-stepped or swipe-rotated wireframe globe, incursion alert every 10 seconds, Chronomonitor, identity card, Searching and Downloading bars, and an Archive of pruned and destroyed realities.
- Incursion alert: Confirm or Right opens the Earth-616 / Earth-828 collision. Left or Back returns.
- Time Door: bottom-to-top Sacred Timeline with a trunk, forked branches, pruned stubs, date markers, and Earth-828 converging on Earth-616.
- Left buttons move previous or back. Right buttons move next or forward.
- RSVP shrinks ORP, bionic, and phrase text so a long word stays inside the frame. Selection uses brackets and an underline.
- Settings include Reduced Motion. With it off, the globe and collision view step on a short timer.
- Reader bookmarks: more than one bookmark per book. The list jumps, and Right or a long Confirm opens rename and delete.
- Chapters: the table of contents jumps to a chapter. Left and Right step to the previous or next chapter.
- Instant **EN / BM** toggle. Bahasa Melayu uses **PVM** (Penguatkuasa Variasi Masa).
- Every TemPad screen works with physical buttons. On X4 Pro, the same screens also take taps, and RSVP supports center tap play/pause, left/right WPM zones, and Sacred Timeline scrubbing.
- **TemPad RSVP** from the library, last book, or reader menu: ORP focal letter with top and bottom ticks, 150–900 WPM, 1W–3W / phrase chunks, sentence and paragraph jumps, Sacred Timeline pruning.
- RSVP writes CrossPoint `progress.bin` so page reading and RSVP stay aligned.
- O.B. guidebook source notes, reading telemetry with a 7-day bar chart, focus timer, quote vault (`/tempad/quotes.txt`), word sprint, desk clock / standby, and a 5-letter timeline puzzle.
- About credits CrossPoint Reader (MIT / GPLv3) and **Built by wartaai.com**.

### Build firmware

```bash
python3 -m pip install -U platformio
# CrossPoint 2.1.0 expects the pioarduino Espressif platform declared in firmware/platformio.ini
cd firmware
pio run -e default    # X3 and X4
pio run -e x3
pio run -e x4
pio run -e x4c        # X4 Classic
pio run -e x4pro      # X4 Pro
```

Host tests for ORP, tokenizer, Sacred Timeline pruning, stats persistence, and the Earth catalog:

```bash
g++ -std=c++17 -O2 -I firmware/src firmware/test/tempad/test_tempad.cpp firmware/src/tempad/TemPadTva.cpp firmware/src/tempad/TemPadL10n.cpp -o /tmp/tempad_tests
/tmp/tempad_tests
```

CrossPoint’s own host tests:

```bash
cmake -S firmware/test -B firmware/build/test
cmake --build firmware/build/test
ctest --test-dir firmware/build/test --output-on-failure
```

### Flash

USB-locked units may need the [Xteink Unlocker](https://crosspointreader.com/#unlock-tool) before any custom firmware can be written. Official CrossPoint remains the recovery image.

Web flasher: open [https://crosspointreader.com/#flash-tools](https://crosspointreader.com/#flash-tools), pick the device, choose **Custom .bin**, and upload the matching `firmware.bin`.

Command line, X3 or X4:

```bash
pip install esptool
esptool.py --chip esp32c3 --port /dev/ttyACM0 --baud 921600 write_flash 0x10000 firmware/.pio/build/default/firmware.bin
```

X4 Classic or X4 Pro:

```bash
esptool.py --chip esp32s3 --port /dev/ttyACM0 --baud 921600 write_flash 0x10000 firmware/.pio/build/x4pro/firmware.bin
```

Use `x4c/firmware.bin` for X4 Classic.

### Dual boot notes

TemPad OS replaces the stock reader firmware in the application slot. It does not install a second OS beside Android; the S4 stays on the Android app. To return an X3/X4/X4 Classic/X4 Pro to official CrossPoint or stock firmware, flash that image with the same web flasher or `esptool` command. Keep a known-good `.bin` before experimenting. Books stay on the SD card; CrossPoint caches live under `/.crosspoint`, and TemPad stats/quotes live under `/tempad`.

### Firmware controls

- TemPad OS menu: Up/Down or Left/Right move the inverted bar, Confirm opens, Back toggles EN/BM. On touch, tap a row.
- RSVP: Confirm play/pause, Left/Right word, Up/Down WPM, long-press Left/Right sentence, page keys paragraph, long-press Confirm saves a quote. Touch: center play/pause, left/right thirds change WPM, drag the timeline to scrub.
- TVA sim: Up/Down move the program or the selected Earth, Left/Right step and rotate the Earth, Confirm opens a program or prunes, Page keys switch TemPad / Guidebook / Archive, Back returns to the monitor and then leaves the sim. Hold Back toggles EN/BM. Bottom bar: PRUNE, TIME DOOR, BACK TO REALITY. On X4 Pro, tap the tabs, icon strip, and bottom bar, and swipe to step the Earth.
- Bookmarks: Confirm jumps, Right opens rename and delete. Chapters: Confirm jumps, Left/Right previous or next chapter.
- Guidebook, quotes, sprint, timer, clock, and puzzle all expose Back plus Confirm, with tap targets on X4 Pro.
