![RSVP TemPad](docs/brand/social-preview.png)

# TemPad RSVP

Offline RSVP reader for the **XTEINK S4** e-ink terminal, styled as a TVA TemPad.

[![Android 11 Go 32-bit](https://img.shields.io/badge/Android%2011%20Go-32--bit-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![XTEINK S4 800x480](https://img.shields.io/badge/XTEINK%20S4-800%C3%97480-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Zero .so](https://img.shields.io/badge/native%20libs-zero%20.so-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![EN/BM](https://img.shields.io/badge/language-EN%2FBM-black)](https://github.com/fhmzhroffcl/rsvptvatempad)
[![Built by wartaai.com](https://img.shields.io/badge/built%20by-wartaai.com-black)](https://wartaai.com)

- Package: `com.tempadrsvp.eink`
- Target: 32-bit Android 11 Go (API 30), `minSdk 26`, landscape 800×480
- Hardware: XTEINK S4 · Rockchip RK3326 · 219 PPI e-ink
- No native `.so` libraries
- Built by [wartaai.com](https://wartaai.com)
- Source: [github.com/fhmzhroffcl/rsvptvatempad](https://github.com/fhmzhroffcl/rsvptvatempad)

## Screenshots

![Archive home](docs/screenshots/tempad-home-800x480.png)

![RSVP reader](docs/screenshots/tempad-reader-800x480.png)

![TVA TemPad simulation](docs/screenshots/tempad-tva-sim-800x480.png)

![Splash, settled on the Direction A lockup](docs/screenshots/tempad-splash-800x480.png)

![Book loading, Direction A](docs/screenshots/tempad-loading-800x480.png)

## Features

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

## Tech stack

- Kotlin, Android Views, Canvas drawing
- KOReader-compatible Books folder and Rockchip e-ink refresh hooks
- PDFBox-Android and `PdfRenderer` for PDF text and covers
- Jsoup EPUB spine extraction
- Spritz-style ORP focal alignment
- SharedPreferences for reading position, settings, language, and bookmarks

## Build

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Sideload

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On first launch, grant storage access so the terminal can scan `/storage/emulated/0/Books`. Copy EPUB, PDF, or TXT files into that folder, or use **IMPORT** to browse device folders or paste text.

## Controls

- Home: tap a cover to open. **RESUME** returns to the last book. Edge taps and **PREV / NEXT** page the shelf.
- Reader: play / pause, slower / faster, back one word, chapter, bookmark, mode badge, ghost clear, and settings.
- Tap the center viewport to play or pause. Left / right taps jump by the Settings jump size.
- Drag the Sacred Timeline to scrub. Playback pauses while dragging and the position saves on release.
- Volume and page keys follow the mapping in Settings.
