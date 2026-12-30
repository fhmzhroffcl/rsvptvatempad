#include "TemPadCjkFont.h"

#include <EpdFontFamily.h>
#include <GfxRenderer.h>
#include <HalStorage.h>
#include <SdCardFont.h>

#include <cstdio>

#include "CrossPointSettings.h"
#include "fontIds.h"

namespace tempad {
namespace {

constexpr int kSlotCount = 6;
constexpr uint8_t kSizes[kSlotCount] = {8, 10, 12, 14, 16, 18};
constexpr int kFontIds[kSlotCount] = {0x434A4B01, 0x434A4B02, 0x434A4B03, 0x434A4B04, 0x434A4B05, 0x434A4B06};

SdCardFont gFonts[kSlotCount];
bool gLoaded[kSlotCount] = {};
bool gPresent = false;
bool gProbed = false;
int gResident = 0;

int slotFor(uint8_t size) {
  for (int i = 0; i < kSlotCount; ++i) {
    if (kSizes[i] == size) return i;
  }
  return 2;
}

bool findPack(char* path, size_t pathLen, uint8_t size) {
  std::snprintf(path, pathLen, "/fonts/NotoSansCJK/NotoSansCJK_%u.cpfont", size);
  if (Storage.exists(path)) return true;
  std::snprintf(path, pathLen, "/.fonts/NotoSansCJK/NotoSansCJK_%u.cpfont", size);
  return Storage.exists(path);
}

void unloadSlot(GfxRenderer& renderer, int slot) {
  if (!gLoaded[slot]) return;
  renderer.removeFont(kFontIds[slot]);
  gLoaded[slot] = false;
  gResident--;
}

bool loadSlot(GfxRenderer& renderer, int slot) {
  if (gLoaded[slot]) return true;
  if (gResident >= 4) {
    // Keep the set small: drop the oldest non-requested slot.
    for (int i = 0; i < kSlotCount; ++i) {
      if (gLoaded[i] && i != slot) {
        unloadSlot(renderer, i);
        break;
      }
    }
  }
  char path[96];
  if (!findPack(path, sizeof(path), kSizes[slot])) return false;
  if (!gFonts[slot].load(path)) return false;
  EpdFont* regular = gFonts[slot].getEpdFont(0);
  if (!regular) return false;
  EpdFont* bold = gFonts[slot].getEpdFont(1);
  EpdFontFamily family(kSizes[slot], regular, bold ? bold : regular);
  renderer.registerSdCardFont(kFontIds[slot], &gFonts[slot]);
  renderer.insertFont(kFontIds[slot], family);
  gLoaded[slot] = true;
  gResident++;
  return true;
}

void attachSize(GfxRenderer& renderer, int primaryId, uint8_t size) {
  const int slot = slotFor(size);
  if (!loadSlot(renderer, slot)) return;
  renderer.setGlyphFallbackFont(primaryId, kFontIds[slot]);
}

}  // namespace

bool probeCjkPack() {
  if (gProbed) return gPresent;
  gProbed = true;
  char path[96];
  gPresent = findPack(path, sizeof(path), 12) || findPack(path, sizeof(path), 16);
  return gPresent;
}

bool loadCjkFallback(GfxRenderer& renderer) {
  if (!probeCjkPack()) return false;
  // Boot only records that the pack exists. Faces load on first use.
  (void)renderer;
  return true;
}

bool ensureCjkFonts(GfxRenderer& renderer) {
  if (!probeCjkPack()) return false;
  attachSize(renderer, SMALL_FONT_ID, 8);
  attachSize(renderer, UI_10_FONT_ID, 10);
  attachSize(renderer, UI_12_FONT_ID, 12);
  const uint8_t reader = SETTINGS.fontPointSize;
  const int readerId = SETTINGS.getReaderFontId();
  if (readerId == NOTOSANS_12_FONT_ID || readerId == NOTOSANS_14_FONT_ID || readerId == NOTOSANS_16_FONT_ID ||
      readerId == NOTOSANS_18_FONT_ID) {
    uint8_t size = 14;
    if (readerId == NOTOSANS_12_FONT_ID) size = 12;
    else if (readerId == NOTOSANS_16_FONT_ID) size = 16;
    else if (readerId == NOTOSANS_18_FONT_ID) size = 18;
    attachSize(renderer, readerId, size);
  }
  (void)reader;
  return true;
}

bool cjkPackReady() { return probeCjkPack(); }

const char* cjkMissingMessage() { return "CHINESE FONT PACK MISSING  COPY fonts/NotoSansCJK TO SD"; }

void preferCjkFallback(GfxRenderer& renderer, const char* text) {
  (void)text;
  ensureCjkFonts(renderer);
}

}  // namespace tempad
