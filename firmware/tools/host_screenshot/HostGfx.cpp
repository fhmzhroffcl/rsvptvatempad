#include "GfxRenderer.h"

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

void GfxRenderer::clearScreen() { std::fill(px_.begin(), px_.end(), 255); }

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

int GfxRenderer::getTextWidth(int fontId, const char* text, EpdFontFamily::Style style) const {
  const EpdFontFamily* family = font(fontId);
  if (!family || !text) return 0;
  int w = 0, h = 0;
  family->getTextDimensions(text, &w, &h, style);
  return w;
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
  while ((cp = utf8NextCodepoint(&cursorText))) {
    EpdGlyph scratch;
    const EpdGlyph* glyph = family->getGlyph(cp, scratch, style, nullptr);
    if (!glyph) continue;
    if (prevCp) cursor += fp4::toPixel(prevAdvance + family->getKerning(prevCp, cp, style));
    EpdFont face(const_cast<EpdFontData*>(data));
    drawGlyph(face, *glyph, cursor, baseline, black);
    prevAdvance = glyph->advanceX;
    prevCp = cp;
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
