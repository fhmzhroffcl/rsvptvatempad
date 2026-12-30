#pragma once

#include <EpdFontFamily.h>

#include <map>
#include <vector>

#include "HalDisplay.h"

namespace BidiUtils {
enum class BidiBaseDir : signed char { AUTO = -1, LTR = 0, RTL = 1 };
}

class GfxRenderer {
 public:
  explicit GfxRenderer(int width, int height);
  void insertFont(int fontId, EpdFontFamily font);
  int getScreenWidth() const { return width_; }
  int getScreenHeight() const { return height_; }
  void clearScreen();
  void invertScreen();
  void displayBuffer(HalDisplay::RefreshMode mode = HalDisplay::FAST_REFRESH);
  void drawPixel(int x, int y, bool black) const;
  void drawLine(int x1, int y1, int x2, int y2, bool black) const;
  void drawLine(int x1, int y1, int x2, int y2, int lineWidth, bool black) const;
  void fillRect(int x, int y, int w, int h, bool black) const;
  void drawRect(int x, int y, int w, int h, bool black) const;
  int getTextWidth(int fontId, const char* text, EpdFontFamily::Style style = EpdFontFamily::REGULAR) const;
  void drawText(int fontId, int x, int y, const char* text, bool black = true,
                EpdFontFamily::Style style = EpdFontFamily::REGULAR) const;
  void drawCenteredText(int fontId, int y, const char* text, bool black = true,
                        EpdFontFamily::Style style = EpdFontFamily::REGULAR) const;
  const std::vector<uint8_t>& pixels() const { return px_; }
  bool savePgm(const char* path) const;
  void clearTextBoxes();
  int checkTextLayout(const char* screen, int margin = 2) const;

 private:
  int width_;
  int height_;
  struct TextBox {
    int x;
    int y;
    int w;
    int h;
    char text[48];
  };
  mutable std::vector<uint8_t> px_;
  mutable std::vector<TextBox> boxes_;
  std::map<int, EpdFontFamily> fonts_;
  const EpdFontFamily* font(int fontId) const;
  void drawGlyph(const EpdFont& face, const EpdGlyph& glyph, int baselineX, int baselineY, bool black) const;
};
