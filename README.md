![RSVP TemPad](docs/brand/social-preview.png)

# TemPad RSVP 5.2.5

TVA TemPad reading software for Xteink e-ink hardware. The Android app runs on the S4. TemPad OS firmware runs on the X3, X4, X4 Classic, and X4 Pro.

Built by [wartaai.com](https://wartaai.com). Source: [github.com/fhmzhroffcl/rsvptvatempad](https://github.com/fhmzhroffcl/rsvptvatempad).

## Download

[Latest release](https://github.com/fhmzhroffcl/rsvptvatempad/releases/latest) · [v5.2.5](https://github.com/fhmzhroffcl/rsvptvatempad/releases/tag/v5.2.5)

| File | Device |
| --- | --- |
| [tempad-rsvp-s4-5.2.5.apk](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/tempad-rsvp-s4-5.2.5.apk) | XTEINK S4 |
| [tempad-x3-firmware.bin](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/tempad-x3-firmware.bin) | Xteink X3 |
| [tempad-x4-firmware.bin](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/tempad-x4-firmware.bin) | Xteink X4 |
| [tempad-x4classic-firmware.bin](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/tempad-x4classic-firmware.bin) | X4 Classic |
| [tempad-x4pro-firmware.bin](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/tempad-x4pro-firmware.bin) | X4 Pro |
| [SHA256SUMS](https://github.com/fhmzhroffcl/rsvptvatempad/releases/download/v5.2.5/SHA256SUMS) | Checksums |

The S4 APK is signed with the same debug key as 5.2.3 and 5.2.4, so `adb install -r` replaces those builds. The X3 and X4 firmware files are the shared ESP32-C3 image, published under both names. X4 Classic and X4 Pro are separate ESP32-S3 images.

## Devices

| Device | Software | Chip | Panel | Input |
| --- | --- | --- | --- | --- |
| XTEINK S4 | Android 5.2.5, versionCode 12 | RK3326 | 800×480 landscape | Touch |
| Xteink X3 | TemPad OS | ESP32-C3 | 528×792 portrait | Buttons |
| Xteink X4 | TemPad OS | ESP32-C3 | 480×800 portrait | Buttons |
| X4 Classic | TemPad OS | ESP32-S3 | 800×480 | Buttons |
| X4 Pro | TemPad OS | ESP32-S3 | 800×480 | Buttons and touch |

X3 and X4 share one C3 image. The panel is detected at boot. X4 Classic uses the same display stack as X4 Pro and has no touchscreen. The S4 app has no native `.so` libraries. Package `com.tempadrsvp.eink`, `minSdk 26`, `targetSdk 30`.

---

## Android app (XTEINK S4)

The archive is the home screen. Books come from `/storage/emulated/0/Books`, or from **IMPORT**.

![Archive](docs/screenshots/s4-archive.png)

![RSVP reader](docs/screenshots/s4-reader.png)

![Bookmarks](docs/screenshots/s4-bookmarks.png)

![Chapters](docs/screenshots/s4-chapters.png)

![TVA monitor](docs/screenshots/s4-tva-monitor.png)

![Time Door](docs/screenshots/s4-tva-timedoor.png)

![Case file](docs/screenshots/s4-tva-casefile.png)

![Incursion](docs/screenshots/s4-tva-incursion.png)

![Chronomonitor](docs/screenshots/s4-tva-redline.png)

![O.B. guidebook](docs/screenshots/s4-tva-guidebook.png)

### RSVP

- Modes: **ORP**, **CENTER**, **BIONIC**, and **CONTEXT**.
- Chunks: 1W, 2W, 3W, 4W, or phrase.
- WPM 100–900, default 260. Steps are 10, 20, 25, or 50.
- Focal styles: bold with ticks, invert, underline, or none. Anchor 30, 36, 42, or 50 percent.
- Pause weight Off / Mild / Normal / Heavy. Optional warm-up ramp. Rewind on resume: off, 3 words, 5 words, or sentence.
- Fonts: mono, sans, or serif. Sizes XS through XXL.
- Drag the Sacred Timeline to scrub. Playback pauses while dragging. Finished pages are pruned from the bar.
- Left and right taps jump by the Settings jump size: sentence, a word count, or paragraph. Center tap plays or pauses.
- Volume and page keys follow Settings: sentence jump, WPM, or play/pause. Left-side keys are previous. Right-side keys are next.

### Bookmarks and chapters

- **BOOKMARKS** saves the current word, chapter, percent, snippet, and time. The old single bookmark is migrated into the list.
- Open the list from the bookmark button, a long-press on that button, a long-press on the next key, or a long-press on an archive row. Jump, rename, or delete.
- **CHAP** opens contents from the EPUB TOC or nav, the PDF outline, or TXT headings. Spine, page range, and percent are fallbacks. Previous and next chapter are on that screen. A long-press on the previous key opens it from the reader.

### Library and covers

- EPUB, PDF, and TXT. Paste text from **IMPORT**.
- Each shelf row shows cover art that fills the thumbnail height, plus the title and author. The row already shows the title, so the shelf thumbnail does not repeat it inside a padded frame.
- The cover generator looks up Open Library, then Google Books. English-looking titles prefer English-language editions, then fall back if no usable cover is found. **The Time Machine** uses an English edition.
- Processing styles: original grayscale, TVA halftone, TVA dither, and TVA FS. FS is the default.
- Long-press a book for **FIND ANOTHER COVER**, **USE EMBEDDED**, or **KEEP ORIGINAL COVER**. Titles containing “Dark Reign” keep the embedded cover.
- Settings **REGENERATE COVERS** clears the cache. **EXPORT COVERS** writes the current shelf covers to `Books/.tempad-covers`.

### TVA TemPad

- 52 sourced realities. The catalog and citations are in [docs/earths.md](docs/earths.md). Filters: MCU, COMICS, and PRUNED.
- Monitor programs: Earth monitor, Confirm Identity, Chronomonitor, Earth lineup, and the O.B. guidebook.
- A wireframe globe, coordinates, and variance energy sit beside the selected Earth. Swipe to step Earths.
- **TIME DOOR** draws the branching Sacred Timeline. Tap a branch, then tap again to travel. A long-press on a branch prunes it.
- Archive rows open a case file with a readable event summary. **OPEN IN RSVP** reads that file. **READ ALL** reads the filtered set.
- Incursion frequency is **OFF**, **CALM**, **NORMAL**, or **CHAOS**. Calm is the default. Calm waits 90–120 seconds, Normal 60–100, Chaos 45–70. Confirm opens the Earth-616 / Earth-828 collision. Left or Back returns.
- Chronomonitor climbs toward a redline. Reduced motion slows that climb.
- **BACK TO REALITY** leaves the simulator. Language toggles live between English and Bahasa Melayu. Bahasa Melayu uses PVM, Garis Masa Suci, and Pangkas.
- Home bar: **TVA**, **ARCHIVE**, **IMPORT**, **RESUME**, **SET**. **PREV** and **NEXT** page the shelf.

### Install

```bash
adb install -r tempad-rsvp-s4-5.2.5.apk
```

On first launch, grant storage so the app can scan `/storage/emulated/0/Books`.

### Build the APK

```bash
./gradlew assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Unit tests:

```bash
./gradlew testDebugUnitTest
```

The release APK is that debug build, signed with the Android debug key whose certificate SHA-256 is `19ab4dcfb035b2a586b66e7d8931295168d7941b8d893fa55a59933f9e72c2ef`.

---

## TemPad OS firmware

CrossPoint Reader 2.1.0 with a TVA TemPad shell. It keeps the CrossPoint library, page reader, Wi-Fi transfer, OPDS, Calibre, BLE page turner, and OTA path.

![TemPad OS home, X4](docs/screenshots/firmware/home-x4-480x800.png)

![TemPad OS home, X3](docs/screenshots/firmware/home-x3-528x792.png)

![TemPad OS home, X4 Pro](docs/screenshots/firmware/home-x4pro-touch-480x800.png)

![RSVP](docs/screenshots/firmware/rsvp-x4-480x800.png)

![TVA monitor](docs/screenshots/firmware/tva-monitor-x4-480x800.png)

![Time Door](docs/screenshots/firmware/tva-timeline-x4-480x800.png)

![Pruned archive](docs/screenshots/firmware/tva-archive-x4-480x800.png)

![Settings](docs/screenshots/firmware/settings-x4-480x800.png)

These frames are host framebuffer dumps from `firmware/tools/host_screenshot/build.sh`. X4 and X4 Pro frames are 480×800. X3 frames are 528×792.

### Firmware features

- CrossPoint reads EPUB, TXT, Markdown, and XTC. TemPad RSVP opens EPUB, TXT, and Markdown.
- Home: RSVP speed reader, resume last book, CrossPoint archive, file browser, TVA sim, O.B. guidebook, KOReader progress sync, telemetry, focus timer, quote vault, word sprint, desk clock, timeline puzzle, file transfer, settings, and about.
- RSVP uses an ORP focal letter with ticks. WPM is 150–900. Chunks are 1W, 2W, 3W, or phrase. A long word shrinks so it stays in the frame. Progress is written to CrossPoint `progress.bin`.
- Quote vault reads and writes `/tempad/quotes.txt`. Stats live in `/tempad/stats.txt`.
- TVA monitor lists the same 52 realities, with MCU, COMICS, and PRUNED filters, a wireframe globe, identity, chronomonitor, lineup, archive, and an incursion alert every 10 seconds.
- Confirm or Right on an alert opens the Earth-616 / Earth-828 collision. Left or Back returns.
- On X4 Pro, tap **TIME DOOR** or the **LIN** icon to open the Time Door. Button-only builds draw that control, and the current button loop does not map a physical key to it.
- Bookmarks: more than one per book. Confirm jumps. Right opens rename and delete.
- Chapters: Confirm jumps. Left and Right move to the previous or next chapter.
- Instant EN / BM. Bahasa Melayu uses PVM.
- Settings: language, WPM, chunk, reduced motion, and the CrossPoint settings screen.
- Boot splash steps Direction A, then B, then C, and settles on Direction A.

### Firmware buttons

- Home: Up/Left and Down/Right move the bar. Confirm opens. Back toggles EN/BM. On X4 Pro, tap a row. Back still toggles language.
- RSVP: Confirm play/pause. Left/Right move one word. Up/Down change WPM. Hold Left/Right for a sentence. Page keys move a paragraph. Hold Confirm to save a quote. On X4 Pro, tap the center to play or pause, the side thirds to change WPM, and drag the timeline to scrub.
- TVA: Up/Down move the program on the monitor, or the selected Earth elsewhere. Left/Right step Earths on the monitor. Confirm opens a program, or prunes on the other screens. Page forward opens the download view. Page back opens the archive. Back returns to the monitor, then leaves. Hold Back to toggle EN/BM.
- Bookmarks: Confirm jumps, Right opens rename and delete. Chapters: Confirm jumps, Left/Right previous or next chapter.

### Flash

USB-locked units may need the [Xteink Unlocker](https://crosspointreader.com/#unlock-tool) before a custom image can be written. Official CrossPoint remains the recovery image.

Web flasher: open [crosspointreader.com/#flash-tools](https://crosspointreader.com/#flash-tools), pick the device, choose **Custom .bin**, and upload the matching release file.

Command line:

```bash
pip install esptool
# X3 or X4
esptool.py --chip esp32c3 --port /dev/ttyACM0 --baud 921600 write_flash 0x10000 tempad-x4-firmware.bin
# X4 Classic or X4 Pro
esptool.py --chip esp32s3 --port /dev/ttyACM0 --baud 921600 write_flash 0x10000 tempad-x4pro-firmware.bin
```

Use `tempad-x4classic-firmware.bin` for X4 Classic. TemPad OS replaces the application firmware. It does not install a second OS beside Android. Books stay on the SD card. CrossPoint caches live under `/.crosspoint`. TemPad state lives under `/tempad`.

### Build the firmware

```bash
python3 -m pip install -U platformio
cd firmware
pio run -e x3         # ESP32-C3, same image as x4
pio run -e x4
pio run -e x4c        # X4 Classic
pio run -e x4pro      # X4 Pro
```

`firmware/.pio/build/<env>/firmware.bin` is the image. Host checks:

```bash
g++ -std=c++17 -O2 -I firmware/src firmware/test/tempad/test_tempad.cpp \
  firmware/src/tempad/TemPadTva.cpp firmware/src/tempad/TemPadL10n.cpp -o /tmp/tempad_tests
/tmp/tempad_tests
cmake -S firmware/test -B firmware/build/test
cmake --build firmware/build/test
ctest --test-dir firmware/build/test --output-on-failure
firmware/tools/host_screenshot/build.sh
```

GitHub Actions builds `x3`, `x4`, `default`, `x4c`, and `x4pro` on every push.

---

## Credits and licenses

The Android app credits KOReader’s Rockchip EPD hooks, PDFBox-Android and `PdfRenderer`, Jsoup, and a Spritz-style ORP reader. About shows TemPad RSVP v5.2.5, the S4 hardware line, and this repository.

TemPad OS is based on [CrossPoint Reader](https://github.com/crosspoint-reader/crosspoint-reader) 2.1.0. CrossPoint’s own code is MIT (`firmware/LICENSE`). The combined firmware executable is GPLv3 because it includes wolfSSL. Third-party notices are in `firmware/licenses/`. About on the device shows “MIT + GPLv3 (wolfSSL)” and “Built by wartaai.com”.

The screenshots in this repository use generated shelf art or host framebuffer dumps. They do not include published book covers.
