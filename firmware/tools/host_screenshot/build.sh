#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
FW="$ROOT/firmware"
HOST="$FW/tools/host_screenshot"
OUT="${1:-/tmp/tempad-host-screenshot}"
mkdir -p "$OUT"
g++ -std=c++20 -O2 -Wall \
  -I "$HOST/include" \
  -I "$FW/src" \
  -I "$FW/src/tempad" \
  -I "$FW/lib" \
  -I "$FW/lib/EpdFont" \
  -I "$FW/lib/Utf8" \
  -I "$FW/lib/Memory" \
  -I "$FW/lib/OtShaper" \
  -I "$FW/freeink-sdk/libs/font/FreeInkFont/include" \
  "$HOST/main.cpp" \
  "$HOST/HostGfx.cpp" \
  "$HOST/HostStorage.cpp" \
  "$FW/lib/EpdFont/EpdFont.cpp" \
  "$FW/lib/EpdFont/EpdFontFamily.cpp" \
  "$FW/lib/EpdFont/SdCardFont.cpp" \
  "$FW/lib/EpdFont/ComplexShaper.cpp" \
  "$FW/lib/EpdFont/FlashBlobCache.cpp" \
  "$FW"/lib/OtShaper/*.cpp \
  "$FW/lib/Utf8/Utf8.cpp" \
  "$FW/src/tempad/TemPadBrand.cpp" \
  "$FW/src/tempad/TemPadChrome.cpp" \
  "$FW/src/tempad/TemPadL10n.cpp" \
  "$FW/src/tempad/TemPadState.cpp" \
  "$FW/src/tempad/TemPadStats.cpp" \
  "$FW/src/tempad/TemPadTva.cpp" \
  "$FW/src/tempad/TemPadTvaView.cpp" \
  "$FW/src/tempad/TemPadBook.cpp" \
  "$FW/src/tempad/activities/TemPadHomeActivity.cpp" \
  "$FW/src/tempad/activities/TemPadRsvpActivity.cpp" \
  "$FW/src/tempad/activities/TemPadApps.cpp" \
  -o "$OUT/tempad_screenshot"
"$OUT/tempad_screenshot" "$HOST/sd" "$OUT"
