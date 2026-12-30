#include "TemPadCjkFont.h"

#include <EpdFontFamily.h>
#include <GfxRenderer.h>
#include <HalStorage.h>
#include <SdCardFont.h>

#include <cstdio>

#include "TemPadCjkText.h"
#include "fontIds.h"

namespace tempad {
namespace {

constexpr int kScIds[4] = {0x434A4301, 0x434A4302, 0x434A4303, 0x434A4304};
constexpr int kTcIds[4] = {0x434A4401, 0x434A4402, 0x434A4403, 0x434A4404};
constexpr uint8_t kSizes[4] = {8, 10, 12, 16};

SdCardFont gSc[4];
SdCardFont gTc[4];
bool gReady = false;
bool gTried = false;

bool loadOne(SdCardFont& font, const char* family, uint8_t size) {
  char path[96];
  std::snprintf(path, sizeof(path), "/fonts/%s/%s_%u.cpfont", family, family, size);
  if (Storage.exists(path) && font.load(path)) return true;
  std::snprintf(path, sizeof(path), "/.fonts/%s/%s_%u.cpfont", family, family, size);
  return Storage.exists(path) && font.load(path);
}

void attach(GfxRenderer& renderer, int primaryId, SdCardFont& font, int fontId, uint8_t size) {
  if (!font.getEpdFont(0)) return;
  if (renderer.getFontMap().count(fontId) == 0) {
    EpdFontFamily family(size, font.getEpdFont(0));
    renderer.registerSdCardFont(fontId, &font);
    renderer.insertFont(fontId, family);
  }
  renderer.setGlyphFallbackFont(primaryId, fontId);
}

}  // namespace

bool loadCjkFallback(GfxRenderer& renderer) {
  if (gTried) return gReady;
  gTried = true;
  int loaded = 0;
  for (int i = 0; i < 4; ++i) {
    if (loadOne(gSc[i], "NotoSansSC", kSizes[i])) loaded++;
    if (loadOne(gTc[i], "NotoSansTC", kSizes[i])) loaded++;
  }
  if (loaded == 0) return false;

  const int uiIds[3] = {SMALL_FONT_ID, UI_10_FONT_ID, UI_12_FONT_ID};
  for (int i = 0; i < 3; ++i) {
    if (gSc[i].getEpdFont(0)) attach(renderer, uiIds[i], gSc[i], kScIds[i], kSizes[i]);
    else if (gTc[i].getEpdFont(0)) attach(renderer, uiIds[i], gTc[i], kTcIds[i], kSizes[i]);
  }
  // Reader faces: 12/14 use the 12 pt CJK face, 16/18 use 16 pt.
  const int readerIds[4] = {NOTOSANS_12_FONT_ID, NOTOSANS_14_FONT_ID, NOTOSANS_16_FONT_ID, NOTOSANS_18_FONT_ID};
  const int readerSlot[4] = {2, 2, 3, 3};
  for (int i = 0; i < 4; ++i) {
    const int slot = readerSlot[i];
    if (gSc[slot].getEpdFont(0)) attach(renderer, readerIds[i], gSc[slot], kScIds[slot], kSizes[slot]);
    else if (gTc[slot].getEpdFont(0)) attach(renderer, readerIds[i], gTc[slot], kTcIds[slot], kSizes[slot]);
  }
  gReady = true;
  return true;
}

bool cjkPackReady() { return gReady; }

const char* cjkMissingMessage() {
  return "CHINESE FONT PACK MISSING  COPY fonts/NotoSansSC TO SD";
}

void preferCjkFallback(GfxRenderer& renderer, const char* text) {
  if (!gReady || !text) return;
  const bool traditional = cjk::prefersTraditional(text);
  const int uiIds[3] = {SMALL_FONT_ID, UI_10_FONT_ID, UI_12_FONT_ID};
  for (int i = 0; i < 3; ++i) {
    const bool useTc = traditional && gTc[i].getEpdFont(0);
    SdCardFont& font = useTc ? gTc[i] : gSc[i];
    const int id = useTc ? kTcIds[i] : kScIds[i];
    if (font.getEpdFont(0)) attach(renderer, uiIds[i], font, id, kSizes[i]);
  }
}

}  // namespace tempad
