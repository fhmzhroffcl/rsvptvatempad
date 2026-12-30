#include "TemPadCjkFont.h"

#include <EpdFontFamily.h>
#include <Epub.h>
#include <GfxRenderer.h>
#include <HalStorage.h>
#include <SdCardFont.h>

#include <cstdio>
#include <cstring>

#include "CrossPointSettings.h"
#include "SdCardFontSystem.h"
#include "TemPadCjkText.h"
#include "fontIds.h"

namespace tempad {
namespace {

constexpr int kUiSlots = 2;
constexpr uint8_t kUiSizes[kUiSlots] = {10, 12};
constexpr int kUiFontIds[kUiSlots] = {0x434A4B02, 0x434A4B03};

SdCardFont gUiFonts[kUiSlots];
bool gUiLoaded[kUiSlots] = {};
bool gPresent = false;
bool gProbed = false;
bool gChineseBook = false;

bool findPack(char* path, size_t pathLen, uint8_t size) {
  std::snprintf(path, pathLen, "/fonts/NotoSansCJK/NotoSansCJK_%u.cpfont", size);
  if (Storage.exists(path)) return true;
  std::snprintf(path, pathLen, "/.fonts/NotoSansCJK/NotoSansCJK_%u.cpfont", size);
  return Storage.exists(path);
}

int uiSlotFor(int primaryId) {
  if (primaryId == UI_12_FONT_ID) return 1;
  return 0;
}

void unloadUiSlot(GfxRenderer& renderer, int slot) {
  if (!gUiLoaded[slot]) return;
  renderer.removeFont(kUiFontIds[slot]);
  gUiFonts[slot].unload();
  gUiLoaded[slot] = false;
}

bool loadUiSlot(GfxRenderer& renderer, int slot) {
  if (gUiLoaded[slot]) return true;
  char path[96];
  if (!findPack(path, sizeof(path), kUiSizes[slot])) return false;
  if (!gUiFonts[slot].load(path)) return false;
  EpdFont* regular = gUiFonts[slot].getEpdFont(0);
  if (!regular) {
    gUiFonts[slot].unload();
    return false;
  }
  EpdFont* bold = gUiFonts[slot].getEpdFont(1);
  EpdFontFamily family(kUiSizes[slot], regular, bold ? bold : regular);
  renderer.registerSdCardFont(kUiFontIds[slot], &gUiFonts[slot]);
  renderer.insertFont(kUiFontIds[slot], family);
  gUiLoaded[slot] = true;
  return true;
}

bool languageIsChinese(const std::string& language) {
  if (language.size() < 2) return false;
  const char a = language[0] | 0x20;
  const char b = language[1] | 0x20;
  return a == 'z' && b == 'h';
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
  (void)renderer;
  return probeCjkPack();
}

bool ensureCjkFonts(GfxRenderer& renderer) {
  // Reader pages use the SD family itself. UI lists attach a face only when
  // a visible row actually contains Chinese.
  (void)renderer;
  return probeCjkPack();
}

bool ensureUiCjkFallback(GfxRenderer& renderer, int primaryFontId, const char* text) {
  if (!text || !cjk::containsCjk(text) || !probeCjkPack()) return false;
  // A Chinese book already installed NotoSansCJK as the reader family, and
  // sdFontSystem then attached size-matched UI fallbacks.
  if (SETTINGS.sessionSdFontFamily[0] != '\0') return true;
  const int slot = uiSlotFor(primaryFontId);
  if (!loadUiSlot(renderer, slot)) return false;
  renderer.setGlyphFallbackFont(primaryFontId, kUiFontIds[slot]);
  if (primaryFontId != UI_10_FONT_ID) renderer.setGlyphFallbackFont(UI_10_FONT_ID, kUiFontIds[0]);
  return true;
}

bool cjkPackReady() { return probeCjkPack(); }

const char* cjkMissingMessage() { return "CHINESE FONT PACK MISSING  COPY fonts/NotoSansCJK TO SD"; }

void preferCjkFallback(GfxRenderer& renderer, const char* text) { ensureUiCjkFallback(renderer, UI_10_FONT_ID, text); }

bool bookLooksChinese(Epub& epub) {
  if (languageIsChinese(epub.getLanguage())) return true;
  if (cjk::containsCjk(epub.getTitle().c_str())) return true;
  const int tocCount = epub.getTocItemsCount();
  for (int i = 0; i < tocCount && i < 32; ++i) {
    if (cjk::containsCjk(epub.getTocItem(i).title.c_str())) return true;
  }
  // Body-only Chinese: one sample at open, never again on page render.
  if (epub.getSpineItemsCount() > 0) {
    size_t size = 0;
    const auto item = epub.getSpineItem(0);
    uint8_t* bytes = epub.readItemContentsToBytes(item.href, &size, true);
    if (bytes) {
      const size_t n = size < 2048 ? size : 2048;
      std::string sample(reinterpret_cast<char*>(bytes), n);
      free(bytes);
      if (cjk::containsCjk(sample.c_str())) return true;
    }
  }
  return false;
}

void prepareChineseBook(GfxRenderer& renderer, Epub& epub) {
  gChineseBook = bookLooksChinese(epub);
  if (!gChineseBook || !probeCjkPack()) return;
  if (!sdFontSystem.registry().findFamily("NotoSansCJK")) sdFontSystem.refreshRegistry();
  if (!sdFontSystem.registry().findFamily("NotoSansCJK")) return;
  std::strncpy(SETTINGS.sessionSdFontFamily, "NotoSansCJK", sizeof(SETTINGS.sessionSdFontFamily) - 1);
  SETTINGS.sessionSdFontFamily[sizeof(SETTINGS.sessionSdFontFamily) - 1] = '\0';
  sdFontSystem.ensureLoaded(renderer);
}

void releaseChineseBook(GfxRenderer& renderer) {
  gChineseBook = false;
  if (SETTINGS.sessionSdFontFamily[0] == '\0') return;
  SETTINGS.sessionSdFontFamily[0] = '\0';
  sdFontSystem.ensureLoaded(renderer);
}

bool chineseBookActive() { return gChineseBook; }

}  // namespace tempad
