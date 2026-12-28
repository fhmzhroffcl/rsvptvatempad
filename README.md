![RSVP TemPad](docs/brand/social-preview.png)

# TemPad RSVP

TVA TemPad reading software for Xteink e-ink hardware.

- **Android app** for the **XTEINK S4**
- **TemPad OS firmware** for **X3**, **X4**, **X4 Classic**, and **X4 Pro**

Built by [wartaai.com](https://wartaai.com). Source: [github.com/fhmzhroffcl/rsvptvatempad](https://github.com/fhmzhroffcl/rsvptvatempad).

The ESP32 firmware is based on [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) 2.1.0 (MIT). The combined firmware image is GPLv3 because it includes wolfSSL. See `firmware/LICENSE` and `firmware/licenses/`.

---

## Android (XTEINK S4)

Offline RSVP reader for the **XTEINK S4** e-ink terminal, styled as a TVA TemPad.

[![Android 11 Go 32-bit](https://img.shields.io/badge/Android%2011%20Go-32--bit-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![XTEINK S4 800x480](https://img.shields.io/badge/XTEINK%20S4-800%C3%97480-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Zero .so](https://img.shields.io/badge/native%20libs-zero%20.so-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![EN/BM](https://img.shields.io/badge/language-EN%2FBM-black)](https://github.com/fhmzhroffcl/rsvptvatempad)

- Package: `com.tempadrsvp.eink`
- Target: 32-bit Android 11 Go (API 30), `minSdk 26`, landscape 800×480
- Hardware: XTEINK S4 · Rockchip RK3326 · 219 PPI e-ink
- No native `.so` libraries

### Screenshots

![Archive home](docs/screenshots/tempad-home-800x480.png)

![RSVP reader](docs/screenshots/tempad-reader-800x480.png)

![TVA TemPad simulation](docs/screenshots/tempad-tva-sim-800x480.png)

![Splash, settled on the Direction A lockup](docs/screenshots/tempad-splash-800x480.png)

![Book loading, Direction A](docs/screenshots/tempad-loading-800x480.png)

### Features

- **Archive / Arkib** is the default screen after splash. Book covers load from `/storage/emulated/0/Books`.
- Five-button terminal bar: **TVA / PVM**, **ARCHIVE / ARKIB**, **IMPORT / MUAT**, **RESUME / SAMBUNG**, **SET / TETAPAN**.
- Dedicated **PREV / NEXT** pagination (`SEBELUM` / `SETERUS`) with `PAGE n / n`.
- Instant **EN / BM** toggle on the header, Settings, and onboarding. Bahasa Melayu uses PVM, Garis Masa Suci, Pangkas, and the rest of the terminal copy.
- Horizontal e-ink RSVP with ORP, Center, Bionic, and Context modes, phrase chunking, WPM 100–900, and a scrubbable Sacred Timeline that prunes finished pages.
- Reader and Home controls use the official RSVP TemPad vector icons, tinted black or white, on the hairline command strips.
- Splash and book loading step through the three 1-bit logo directions (branching thread, time loop, word stream) at 400ms, then the splash settles on the Direction A lockup.
- **TVA TemPad Simulation**: inspect branches, prune a nexus, open a Time Door, and read the O.B. guidebook in RSVP.
- Framed book-loading overlay with calibrating, extracting, and indexing steps.
- First-run onboarding, plus **RUN ONBOARDING / ULANG PANDUAN MULA** in Settings.
- Static TVA splash, then a 1-bit stepped boot sequence on onboarding. The reader itself stays animation-free.
- Settings **ABOUT / PERIHAL**: TemPad RSVP v5.1, hardware line, repository, and credits.

### Tech stack

- Kotlin, Android Views, Canvas drawing
- KOReader-compatible Books folder and Rockchip e-ink refresh hooks
- PDFBox-Android and `PdfRenderer` for PDF text and covers
- Jsoup EPUB spine extraction
- Spritz-style ORP focal alignment
- SharedPreferences for reading position, settings, language, and bookmarks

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

- Home: tap a cover to open. **RESUME** returns to the last book. Edge taps and **PREV / NEXT** page the shelf.
- Reader: play / pause, slower / faster, back one word, chapter, bookmark, mode badge, ghost clear, and settings.
- Tap the center viewport to play or pause. Left / right taps jump by the Settings jump size.
- Drag the Sacred Timeline to scrub. Playback pauses while dragging and the position saves on release.
- Volume and page keys follow the mapping in Settings.

---

## TemPad OS ESP32 firmware (X3 / X4 / X4 Classic / X4 Pro)

CrossPoint-based TemPad OS for non-Android Xteink readers. It keeps CrossPoint’s reader, library, Wi-Fi / Calibre / OPDS transfer, KOReader progress sync, BLE page turner, and OTA path, then adds the TVA TemPad shell and apps.

| Device | MCU | Input | PlatformIO env | Verified build |
| --- | --- | --- | --- | --- |
| Xteink X3 | ESP32-C3 | Physical buttons | `x3` or `default` | `firmware.bin` 5,441,920 bytes; RAM 20.9% (68,624 / 327,680); flash 82.8% |
| Xteink X4 | ESP32-C3 | Physical buttons | `x4` or `default` | same C3 image class as X3; RAM 20.9%; flash 82.8% |
| Xteink X4 Classic | ESP32-S3 | Physical buttons | `x4c` | `firmware.bin` 5,322,464 bytes; RAM 34.7% (113,700 / 327,680); flash 81.1% |
| Xteink X4 Pro | ESP32-S3 | Buttons + GT911 touch | `x4pro` | `firmware.bin` 5,345,392 bytes; RAM 34.7% (113,852 / 327,680); flash 81.5% |

X3 and X4 share one ESP32-C3 image. The firmware detects the panel at boot.

### Firmware features

- Full CrossPoint ebook reader for EPUB, TXT, Markdown, and XTC, plus library, file browser, Wi-Fi transfer, OPDS, Calibre, BLE page turner, and OTA.
- **KOReader progress sync** from the TemPad OS menu and from the reader menu.
- Boot splash steps Direction A (branching thread) → B (time loop) → C (word stream), then settles on Direction A. Sleep/standby uses the 1-bit mark and wordmark.
- Hairline terminal chrome, inverted selection bars, and footer button hints. No boxed button frames.
- Instant **EN / BM** toggle. Bahasa Melayu uses **PVM** (Penguatkuasa Variasi Masa).
- Every TemPad screen works with physical buttons. On X4 Pro, the same screens also take taps, and RSVP supports center tap play/pause, left/right WPM zones, and Sacred Timeline scrubbing.
- **TemPad RSVP** from the library, last book, or reader menu: ORP focal letter with top and bottom ticks, 150–900 WPM, 1W–3W / phrase chunks, sentence and paragraph jumps, Sacred Timeline pruning.
- RSVP writes CrossPoint `progress.bin` so page reading and RSVP stay aligned.
- TVA TemPad prop simulator, O.B. guidebook, reading telemetry with a 7-day bar chart, focus timer, quote vault (`/tempad/quotes.txt`), word sprint, desk clock / standby, and a 5-letter timeline puzzle.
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

Host tests for ORP, tokenizer, Sacred Timeline pruning, and stats persistence:

```bash
g++ -std=c++17 -O2 -I firmware/src firmware/test/tempad/test_tempad.cpp -o /tmp/tempad_tests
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
- TVA sim: Up/Down select, Confirm prune, Left/Right Time Door.
- Guidebook, quotes, sprint, timer, clock, and puzzle all expose Back plus Confirm, with tap targets on X4 Pro.
