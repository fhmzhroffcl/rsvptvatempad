#include "TemPadChrome.h"

#include <GfxRenderer.h>

#include "MappedInputManager.h"
#include "TemPadL10n.h"
#include "fontIds.h"

namespace tempad {

int rowHeight(const MappedInputManager& input) { return input.hasTouch() ? kTouchMin : 32; }

void drawHairline(GfxRenderer& renderer, int y) {
  renderer.drawLine(8, y, renderer.getScreenWidth() - 8, y, true);
}

void drawHeader(GfxRenderer& renderer, const char* title, const char* right) {
  renderer.drawText(SMALL_FONT_ID, 10, 8, org(), true);
  renderer.drawText(UI_10_FONT_ID, 10, 24, title, true, EpdFontFamily::BOLD);
  if (right && *right) {
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, right);
    renderer.drawText(SMALL_FONT_ID, renderer.getScreenWidth() - 10 - tw, 10, right, true);
  }
  drawHairline(renderer, 46);
}

void drawFooter(GfxRenderer& renderer, const char* hints) {
  const int y = renderer.getScreenHeight() - 22;
  drawHairline(renderer, y - 6);
  renderer.drawCenteredText(SMALL_FONT_ID, y, hints);
}

void drawInvertedRow(GfxRenderer& renderer, int y, int h, const char* label, bool selected) {
  const int w = renderer.getScreenWidth();
  if (selected) {
    renderer.fillRect(8, y, w - 16, h - 2, true);
    renderer.drawText(UI_10_FONT_ID, 16, y + (h - 14) / 2, label, false);
  } else {
    renderer.drawText(UI_10_FONT_ID, 16, y + (h - 14) / 2, label, true);
    renderer.drawLine(8, y + h - 1, w - 8, y + h - 1, true);
  }
}

bool hitRow(int touchX, int touchY, int top, int rowH, int count, int& row) {
  (void)touchX;
  if (touchY < top || rowH <= 0) return false;
  const int idx = (touchY - top) / rowH;
  if (idx < 0 || idx >= count) return false;
  row = idx;
  return true;
}

}  // namespace tempad
