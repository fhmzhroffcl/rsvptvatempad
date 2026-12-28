#include "TemPadBrand.h"

#include <GfxRenderer.h>
#include <HalDisplay.h>

#include <cmath>
#include <cstring>

#include "TemPadL10n.h"
#include "TemPadState.h"
#include "fontIds.h"

namespace tempad {
namespace {

struct Pt {
  float x;
  float y;
};

void mapPt(float x, float y, int ox, int oy, int size, int& outX, int& outY) {
  outX = ox + static_cast<int>(x * size / 100.f + 0.5f);
  outY = oy + static_cast<int>(y * size / 100.f + 0.5f);
}

void strokeLine(GfxRenderer& r, int x1, int y1, int x2, int y2, int width, bool black) {
  r.drawLine(x1, y1, x2, y2, width, black);
}

void cubic(GfxRenderer& r, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int ox,
           int oy, int size, int width, bool black) {
  constexpr int STEPS = 16;
  int px = 0, py = 0;
  mapPt(x0, y0, ox, oy, size, px, py);
  for (int i = 1; i <= STEPS; ++i) {
    const float t = static_cast<float>(i) / STEPS;
    const float u = 1.f - t;
    const float x = u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3;
    const float y = u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3;
    int nx = 0, ny = 0;
    mapPt(x, y, ox, oy, size, nx, ny);
    strokeLine(r, px, py, nx, ny, width, black);
    px = nx;
    py = ny;
  }
}

void drawDirectionA(GfxRenderer& r, int ox, int oy, int size, bool black) {
  const int w = size >= 64 ? 2 : 1;
  cubic(r, 6, 57, 24, 57, 32, 50, 50, 50, ox, oy, size, w, black);
  cubic(r, 50, 50, 76, 43, 94, 43, 94, 43, ox, oy, size, w, black);
  cubic(r, 72, 46.5f, 78, 45, 82, 38, 92, 30, ox, oy, size, w, black);
  cubic(r, 28, 53.5f, 36, 54, 40, 62, 44, 68, ox, oy, size, w, black);
  int x1, y1, x2, y2;
  mapPt(46.6f, 71.8f, ox, oy, size, x1, y1);
  mapPt(48.4f, 74.6f, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(50, 33, ox, oy, size, x1, y1);
  mapPt(50, 42, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(50, 58, ox, oy, size, x1, y1);
  mapPt(50, 67, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(50, 50, ox, oy, size, x1, y1);
  r.fillRect(x1 - 1, y1 - 1, 3, 3, black);
}

void drawDirectionB(GfxRenderer& r, int ox, int oy, int size, bool black) {
  const int w = size >= 64 ? 2 : 1;
  cubic(r, 6, 62, 24, 62, 38, 62, 47, 54, ox, oy, size, w, black);
  cubic(r, 47, 54, 58, 44, 62, 30, 52, 26, ox, oy, size, w, black);
  cubic(r, 52, 26, 42, 22, 34, 32, 40, 42, ox, oy, size, w, black);
  cubic(r, 40, 42, 46, 52, 56, 58, 72, 60, ox, oy, size, w, black);
  cubic(r, 72, 60, 76, 60.5f, 79, 60.8f, 82, 61, ox, oy, size, w, black);
  int x1, y1, x2, y2;
  mapPt(86.5f, 61.2f, ox, oy, size, x1, y1);
  mapPt(89.0f, 61.2f, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(92.5f, 61.4f, ox, oy, size, x1, y1);
  mapPt(93.5f, 61.4f, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(43.8f, 62, ox, oy, size, x1, y1);
  mapPt(43.8f, 70, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(43.8f, 49.6f, ox, oy, size, x1, y1);
  r.fillRect(x1 - 1, y1 - 1, 3, 3, black);
}

void drawDirectionC(GfxRenderer& r, int ox, int oy, int size, bool black) {
  const int w = size >= 64 ? 2 : 1;
  auto hseg = [&](float x, float len, float y) {
    int x1, y1, x2, y2;
    mapPt(x, y, ox, oy, size, x1, y1);
    mapPt(x + len, y, ox, oy, size, x2, y2);
    strokeLine(r, x1, y1, x2, y2, w, black);
  };
  hseg(8, 7, 50);
  hseg(20, 10, 50);
  hseg(35, 8, 50);
  int x1, y1, x2, y2;
  mapPt(50, 34, ox, oy, size, x1, y1);
  mapPt(50, 43, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  mapPt(50, 57, ox, oy, size, x1, y1);
  mapPt(50, 66, ox, oy, size, x2, y2);
  strokeLine(r, x1, y1, x2, y2, w, black);
  hseg(46, 8, 50);
  hseg(58, 9, 50);
  hseg(72, 6, 50);
  hseg(83, 4, 50);
  hseg(91, 1, 50);
  cubic(r, 8, 58, 30, 58, 40, 62, 50, 62, ox, oy, size, 1, black);
  cubic(r, 50, 62, 74, 58, 92, 58, 92, 58, ox, oy, size, 1, black);
}

}  // namespace

void drawLogo(GfxRenderer& renderer, int x, int y, int size, int direction, bool black) {
  const int d = ((direction % 3) + 3) % 3;
  if (d == 0) drawDirectionA(renderer, x, y, size, black);
  else if (d == 1) drawDirectionB(renderer, x, y, size, black);
  else drawDirectionC(renderer, x, y, size, black);
}

void drawBootSplash(GfxRenderer& renderer, int direction) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  renderer.clearScreen();
  const int mark = w < h ? w / 3 : h / 3;
  drawLogo(renderer, (w - mark) / 2, h / 2 - mark / 2 - 24, mark, direction, true);
  renderer.drawCenteredText(UI_12_FONT_ID, h / 2 + mark / 2 - 8, "RSVP TEMPAD", true, EpdFontFamily::BOLD);
  renderer.drawCenteredText(SMALL_FONT_ID, h / 2 + mark / 2 + 16, orgFull());
  renderer.drawCenteredText(SMALL_FONT_ID, h - 28, builtBy());
}

void drawSleepScreen(GfxRenderer& renderer) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  renderer.clearScreen();
  const int mark = 96;
  drawLogo(renderer, (w - mark) / 2, h / 2 - 70, mark, 0, true);
  renderer.drawCenteredText(UI_12_FONT_ID, h / 2 + 40, "RSVP TEMPAD", true, EpdFontFamily::BOLD);
  renderer.drawCenteredText(SMALL_FONT_ID, h / 2 + 62, t("STANDBY", "SEDIA"));
  renderer.drawCenteredText(SMALL_FONT_ID, h - 28, builtBy());
}

}  // namespace tempad
