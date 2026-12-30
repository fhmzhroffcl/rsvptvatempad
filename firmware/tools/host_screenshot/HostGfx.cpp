#include "GfxRenderer.h"
#include "SdCardFont.h"
#include "fontIds.h"

#include <Utf8.h>

#include <algorithm>
#include <cstdio>
#include <cstring>

GfxRenderer::GfxRenderer(int width, int height) : width_(width), height_(height), px_(static_cast<size_t>(width * height), 255) {}

void GfxRenderer::insertFont(int fontId, EpdFontFamily font) { fonts_.emplace(fontId, font); }

const EpdFontFamily* GfxRenderer::font(int fontId) const {
  const auto it = fonts_.find(fontId);
  return it == fonts_.end() ? nullptr : &it->second;
}

void GfxRenderer::clearScreen() {
  std::fill(px_.begin(), px_.end(), 255);
  boxes_.clear();
}

void GfxRenderer::clearTextBoxes() { boxes_.clear(); }

int GfxRenderer::checkTextLayout(const char* screen, int margin) const {
  int bad = 0;
  for (size_t i = 0; i < boxes_.size(); ++i) {
    const TextBox& a = boxes_[i];
    if (a.x < margin || a.y < 0 || a.x + a.w > width_ - margin || a.y + a.h > height_) {
      std::fprintf(stderr, "LAYOUT %s out of bounds '%s' at %d,%d %dx%d\n", screen, a.text, a.x, a.y, a.w, a.h);
      bad++;
    }
    for (size_t j = i + 1; j < boxes_.size(); ++j) {
      const TextBox& b = boxes_[j];
      const bool apart = a.x + a.w <= b.x || b.x + b.w <= a.x || a.y + a.h <= b.y || b.y + b.h <= a.y;
      const bool alert = std::strstr(a.text, "INCURSION ALERT") || std::strstr(b.text, "INCURSION ALERT") ||
                         std::strstr(a.text, "AMARAN INKURSI") || std::strstr(b.text, "AMARAN INKURSI");
      if (!apart && !alert) {
        std::fprintf(stderr, "LAYOUT %s overlap '%s' and '%s'\n", screen, a.text, b.text);
        bad++;
      }
    }
  }
  return bad;
}

void GfxRenderer::invertScreen() {
  for (auto& p : px_) p = p ? 0 : 255;
}

void GfxRenderer::displayBuffer(HalDisplay::RefreshMode) {}

void GfxRenderer::drawPixel(int x, int y, bool black) const {
  if (x < 0 || y < 0 || x >= width_ || y >= height_) return;
  px_[static_cast<size_t>(y * width_ + x)] = black ? 0 : 255;
}

void GfxRenderer::drawLine(int x1, int y1, int x2, int y2, bool black) const {
  int dx = std::abs(x2 - x1), sx = x1 < x2 ? 1 : -1;
  int dy = -std::abs(y2 - y1), sy = y1 < y2 ? 1 : -1;
  int err = dx + dy;
  while (true) {
    drawPixel(x1, y1, black);
    if (x1 == x2 && y1 == y2) break;
    const int e2 = 2 * err;
    if (e2 >= dy) {
      err += dy;
      x1 += sx;
    }
    if (e2 <= dx) {
      err += dx;
      y1 += sy;
    }
  }
}

void GfxRenderer::drawLine(int x1, int y1, int x2, int y2, int lineWidth, bool black) const {
  const int half = std::max(0, lineWidth / 2);
  for (int o = -half; o <= half; ++o) {
    if (std::abs(x2 - x1) >= std::abs(y2 - y1)) drawLine(x1, y1 + o, x2, y2 + o, black);
    else drawLine(x1 + o, y1, x2 + o, y2, black);
  }
}

void GfxRenderer::fillRect(int x, int y, int w, int h, bool black) const {
  for (int yy = y; yy < y + h; ++yy)
    for (int xx = x; xx < x + w; ++xx) drawPixel(xx, yy, black);
}

void GfxRenderer::drawRect(int x, int y, int w, int h, bool black) const {
  drawLine(x, y, x + w - 1, y, black);
  drawLine(x, y + h - 1, x + w - 1, y + h - 1, black);
  drawLine(x, y, x, y + h - 1, black);
  drawLine(x + w - 1, y, x + w - 1, y + h - 1, black);
}

void GfxRenderer::drawGlyph(const EpdFont& face, const EpdGlyph& glyph, int baselineX, int baselineY, bool black) const {
  if (!face.data || !face.data->bitmap || glyph.width == 0 || glyph.height == 0) return;
  const uint8_t* bitmap = face.data->bitmap + glyph.dataOffset;
  for (int row = 0; row < glyph.height; ++row) {
    for (int col = 0; col < glyph.width; ++col) {
      const int pos = row * glyph.width + col;
      const bool ink = face.data->is2Bit ? (((bitmap[pos >> 2] >> ((3 - (pos & 3)) * 2)) & 0x3) >= 2)
                                         : (((bitmap[pos >> 3] >> (7 - (pos & 7))) & 1) != 0);
      if (ink) drawPixel(baselineX + glyph.left + col, baselineY - glyph.top + row, black);
    }
  }
}

namespace {
SdCardFont gCjk[4];
bool gCjkLoaded[4] = {};
const uint8_t kCjkSizes[4] = {10, 12, 16, 18};

int cjkSlot(int fontId) {
  if (fontId == UI_12_FONT_ID || fontId == NOTOSANS_12_FONT_ID) return 1;
  if (fontId == NOTOSANS_16_FONT_ID) return 2;
  if (fontId == NOTOSANS_18_FONT_ID) return 3;
  return 0;
}

SdCardFont* cjkFont(int fontId) {
  const int slot = cjkSlot(fontId);
  if (!gCjkLoaded[slot]) {
    char path[80];
    std::snprintf(path, sizeof(path), "/fonts/NotoSansCJK/NotoSansCJK_%u.cpfont", kCjkSizes[slot]);
    gCjkLoaded[slot] = gCjk[slot].load(path);
  }
  return gCjkLoaded[slot] ? &gCjk[slot] : nullptr;
}

const EpdGlyph* cjkGlyph(int fontId, uint32_t cp, EpdFontFamily::Style style, EpdGlyph& scratch, EpdFont*& face) {
  SdCardFont* font = cjkFont(fontId);
  if (!font) return nullptr;
  const uint8_t styleIdx = (style & EpdFontFamily::BOLD) ? 1 : 0;
  face = font->getEpdFont(font->getEpdFont(styleIdx) ? styleIdx : 0);
  if (!face) return nullptr;
  return face->getGlyph(cp, scratch);
}
}  // namespace

int GfxRenderer::getTextWidth(int fontId, const char* text, EpdFontFamily::Style style) const {
  const EpdFontFamily* family = font(fontId);
  if (!family || !text) return 0;
  bool missing = false;
  const auto* probe = reinterpret_cast<const uint8_t*>(text);
  uint32_t probeCp;
  while ((probeCp = utf8NextCodepoint(&probe))) {
    if (!family->hasCodepoint(probeCp, style)) missing = true;
  }
  if (!missing) {
    int w = 0, h = 0;
    family->getTextDimensions(text, &w, &h, style);
    return w;
  }
  if (SdCardFont* cjk = cjkFont(fontId)) cjk->prewarm(text, 0x03, true, false);
  int width = 0;
  const auto* cursor = reinterpret_cast<const uint8_t*>(text);
  uint32_t cp;
  while ((cp = utf8NextCodepoint(&cursor))) {
    EpdGlyph scratch;
    if (family->hasCodepoint(cp, style) && family->getGlyph(cp, scratch, style, nullptr)) {
      width += fp4::toPixel(scratch.advanceX);
      continue;
    }
    EpdFont* face = nullptr;
    const EpdGlyph* glyph = cjkGlyph(fontId, cp, style, scratch, face);
    width += glyph ? fp4::toPixel(glyph->advanceX) : 8;
  }
  return width;
}

void GfxRenderer::drawText(int fontId, int x, int y, const char* text, bool black, EpdFontFamily::Style style) const {
  const EpdFontFamily* family = font(fontId);
  if (!family || !text || !*text) return;
  const EpdFontData* data = family->getData(style);
  if (!data) return;
  const int baseline = y + data->ascender;
  int cursor = x;
  int32_t prevAdvance = 0;
  uint32_t prevCp = 0;
  const auto* cursorText = reinterpret_cast<const uint8_t*>(text);
  uint32_t cp;
  int inkL = x;
  int inkT = y;
  int inkR = x;
  int inkB = y;
  bool ink = false;
  while ((cp = utf8NextCodepoint(&cursorText))) {
    EpdGlyph scratch;
    const EpdGlyph* glyph = family->hasCodepoint(cp, style) ? family->getGlyph(cp, scratch, style, nullptr) : nullptr;
    if (!glyph) {
      if (SdCardFont* cjk = cjkFont(fontId)) cjk->prewarm(text, 0x03, false, false);
      EpdFont* face = nullptr;
      EpdGlyph cjkScratch;
      const EpdGlyph* cjkGlyphPtr = cjkGlyph(fontId, cp, style, cjkScratch, face);
      if (!cjkGlyphPtr || !face) continue;
      drawGlyph(*face, *cjkGlyphPtr, cursor, baseline, black);
      cursor += fp4::toPixel(cjkGlyphPtr->advanceX);
      prevCp = 0;
      continue;
    }
    if (prevCp) cursor += fp4::toPixel(prevAdvance + family->getKerning(prevCp, cp, style));
    EpdFont face(const_cast<EpdFontData*>(data));
    drawGlyph(face, *glyph, cursor, baseline, black);
    if (glyph->width > 0 && glyph->height > 0) {
      const int left = cursor + glyph->left;
      const int top = baseline - glyph->top;
      const int right = left + glyph->width;
      const int bottom = top + glyph->height;
      if (!ink) {
        inkL = left;
        inkT = top;
        inkR = right;
        inkB = bottom;
        ink = true;
      } else {
        if (left < inkL) inkL = left;
        if (top < inkT) inkT = top;
        if (right > inkR) inkR = right;
        if (bottom > inkB) inkB = bottom;
      }
    }
    prevAdvance = glyph->advanceX;
    prevCp = cp;
  }
  if (ink) {
    TextBox box;
    box.x = inkL;
    box.y = inkT;
    box.w = inkR - inkL;
    box.h = inkB - inkT;
    std::snprintf(box.text, sizeof(box.text), "%s", text);
    boxes_.push_back(box);
  }
}

void GfxRenderer::drawCenteredText(int fontId, int y, const char* text, bool black, EpdFontFamily::Style style) const {
  const int x = (width_ - getTextWidth(fontId, text, style)) / 2;
  drawText(fontId, x, y, text, black, style);
}

bool GfxRenderer::savePgm(const char* path) const {
  FILE* f = std::fopen(path, "wb");
  if (!f) return false;
  std::fprintf(f, "P5\n%d %d\n255\n", width_, height_);
  const bool ok = std::fwrite(px_.data(), 1, px_.size(), f) == px_.size();
  std::fclose(f);
  return ok;
}
