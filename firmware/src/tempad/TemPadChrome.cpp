#include "TemPadChrome.h"
#include "TemPadCjkText.h"

#include <GfxRenderer.h>
#include <HalClock.h>

#include <cmath>
#include <cstdio>
#include <cstdio>
#include <cstring>
#include <ctime>

#include "MappedInputManager.h"
#include "TemPadL10n.h"
#include "fontIds.h"

namespace tempad {

int rowHeight(const MappedInputManager& input) { return input.hasTouch() ? kTouchMin : 36; }

void drawPaper(GfxRenderer& renderer) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  for (int x = 16; x < w - 10; x += 12) {
    for (int y = 16; y < h - 10; y += 12) renderer.drawPixel(x, y, true);
  }
  renderer.drawRect(4, 4, w - 8, h - 8, true);
}

void drawHairline(GfxRenderer& renderer, int y) {
  renderer.drawLine(8, y, renderer.getScreenWidth() - 8, y, true);
}

void drawHeader(GfxRenderer& renderer, const char* title, const char* right) {
  drawPaper(renderer);
  renderer.drawText(SMALL_FONT_ID, 12, 10, org(), true);
  renderer.drawText(UI_10_FONT_ID, 12, 24, title, true, EpdFontFamily::BOLD);
  if (right && *right) {
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, right);
    renderer.drawText(SMALL_FONT_ID, renderer.getScreenWidth() - 12 - tw, 12, right, true);
  }
  drawHairline(renderer, 46);
}

void formatFieldDate(char* out, int outLen) {
  std::snprintf(out, static_cast<size_t>(outLen), "00.00.0000");
  time_t now = 0;
  if (halClock.isAvailable() && halClock.utcNow(now) && now > 0) {
    std::tm tm{};
    localtime_r(&now, &tm);
    std::snprintf(out, static_cast<size_t>(outLen), "%02d.%02d.%04d", tm.tm_mon + 1, tm.tm_mday, tm.tm_year + 1900);
  }
}

void drawFooter(GfxRenderer& renderer, const char* hints) {
  const int h = renderer.getScreenHeight();
  drawHairline(renderer, h - 48);
  if (hints && *hints) renderer.drawCenteredText(SMALL_FONT_ID, h - 44, hints);
  char date[16];
  formatFieldDate(date, sizeof(date));
  renderer.drawText(SMALL_FONT_ID, 12, h - 22, date, true);
  const char* mark = org();
  const int tw = renderer.getTextWidth(SMALL_FONT_ID, mark);
  renderer.drawText(SMALL_FONT_ID, renderer.getScreenWidth() - 12 - tw, h - 22, mark, true, EpdFontFamily::BOLD);
}

void drawInvertedRow(GfxRenderer& renderer, int y, int h, const char* label, bool selected) {
  const int w = renderer.getScreenWidth();
  const int textY = y + 4;
  if (selected) {
    char marked[80];
    std::snprintf(marked, sizeof(marked), "[ %s ]", label ? label : "");
    renderer.drawText(UI_10_FONT_ID, 14, textY, marked, true, EpdFontFamily::BOLD);
    const int tw = renderer.getTextWidth(UI_10_FONT_ID, marked, EpdFontFamily::BOLD);
    renderer.drawLine(14, y + h - 6, 14 + tw, y + h - 6, true);
  } else {
    renderer.drawText(UI_10_FONT_ID, 18, textY, label, true);
  }
  renderer.drawLine(10, y + h - 1, w - 10, y + h - 1, true);
}

bool hitRow(int touchX, int touchY, int top, int rowH, int count, int& row) {
  (void)touchX;
  if (touchY < top || rowH <= 0) return false;
  const int idx = (touchY - top) / rowH;
  if (idx < 0 || idx >= count) return false;
  row = idx;
  return true;
}

void drawCircle(GfxRenderer& renderer, int cx, int cy, int r, bool black) {
  int x = r;
  int y = 0;
  int err = 1 - r;
  while (x >= y) {
    renderer.drawPixel(cx + x, cy + y, black);
    renderer.drawPixel(cx + y, cy + x, black);
    renderer.drawPixel(cx - y, cy + x, black);
    renderer.drawPixel(cx - x, cy + y, black);
    renderer.drawPixel(cx - x, cy - y, black);
    renderer.drawPixel(cx - y, cy - x, black);
    renderer.drawPixel(cx + y, cy - x, black);
    renderer.drawPixel(cx + x, cy - y, black);
    y++;
    if (err < 0) {
      err += 2 * y + 1;
    } else {
      x--;
      err += 2 * (y - x) + 1;
    }
  }
}

void drawGlobe(GfxRenderer& renderer, int cx, int cy, int r, int step, int seed) {
  if (r < 8) return;
  drawCircle(renderer, cx, cy, r, true);
  const float shift = static_cast<float>(((step % 8) + 8) % 8) / 8.f;
  for (int i = 0; i <= 4; ++i) {
    const float lat = -0.7f + static_cast<float>(i) * 0.35f;
    const int yy = cy + static_cast<int>(lat * static_cast<float>(r));
    const int dy = yy - cy;
    const int half = static_cast<int>(std::sqrt(static_cast<float>(r * r - dy * dy)));
    renderer.drawLine(cx - half, yy, cx + half, yy, true);
  }
  for (int m = 0; m < 6; ++m) {
    const float phase = (static_cast<float>(m) / 6.f + shift) * 6.2831853f;
    int prevX = 0;
    int prevY = 0;
    bool started = false;
    for (int a = -16; a <= 16; ++a) {
      const float lat = static_cast<float>(a) / 16.f * 1.5707963f;
      const int x = cx + static_cast<int>(static_cast<float>(r) * std::cos(lat) * std::sin(phase));
      const int y = cy + static_cast<int>(static_cast<float>(r) * std::sin(lat));
      if (started) renderer.drawLine(prevX, prevY, x, y, true);
      prevX = x;
      prevY = y;
      started = true;
    }
  }
  const int inner = (r - 3) * (r - 3);
  for (int py = cy - r + 4; py < cy + r - 4; py += 3) {
    for (int px = cx - r + 4; px < cx + r - 4; px += 3) {
      const int dx = px - cx;
      const int dy = py - cy;
      if (dx * dx + dy * dy >= inner) continue;
      const int n = (px * 13 + py * 7 + seed + step * 17) & 7;
      if (n == 0 || n == 3) renderer.drawPixel(px, py, true);
    }
  }
}

void drawWrapped(GfxRenderer& renderer, int fontId, int x, int y, int maxWidth, int lineH, int maxLines, const char* text,
                 bool black) {
  if (!text) return;
  char line[72];
  int lines = 0;
  const char* p = text;
  while (*p && lines < maxLines) {
    int n = 0;
    int lastSpace = -1;
    int lastBreak = -1;
    while (p[n] && n < static_cast<int>(sizeof(line) - 4)) {
      const int step = cjk::utf8Len(static_cast<unsigned char>(p[n]));
      if (n + step >= static_cast<int>(sizeof(line) - 1)) break;
      for (int k = 0; k < step; ++k) line[n + k] = p[n + k];
      line[n + step] = 0;
      if (renderer.getTextWidth(fontId, line) > maxWidth) break;
      if (p[n] == ' ') lastSpace = n;
      const char* look = p + n;
      const uint32_t cp = cjk::nextCodepoint(look);
      const char* nextp = look;
      const uint32_t nextCp = *nextp ? cjk::nextCodepoint(nextp) : 0;
      if (cjk::isBreakableCjk(cp) && !cjk::noLineEnd(cp) && !cjk::noLineStart(nextCp)) lastBreak = n + step;
      n += step;
    }
    int breakAt = lastSpace;
    if (lastBreak > breakAt) breakAt = lastBreak;
    if (p[n] && breakAt > 0) n = breakAt;
    if (n <= 0) n = cjk::utf8Len(static_cast<unsigned char>(p[0]));
    std::memcpy(line, p, static_cast<size_t>(n));
    line[n] = 0;
    renderer.drawText(fontId, x, y + lines * lineH, line, black);
    lines++;
    p += n;
    while (*p == ' ') p++;
  }
}

void drawSimFrame(GfxRenderer& renderer, int activeTab, int activeIcon) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  drawPaper(renderer);
  const char* tabs[3] = {t("TEMPAD", "TEMPAD"), t("GUIDEBOOK", "PANDUAN"), t("ARCHIVE", "ARKIB")};
  const int slot = (w - 56) / 3;
  for (int i = 0; i < 3; ++i) {
    const int left = 48 + i * slot;
    const bool on = i == activeTab;
    if (on) renderer.fillRect(left, 10, slot - 4, 22, true);
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, tabs[i], EpdFontFamily::BOLD);
    renderer.drawText(SMALL_FONT_ID, left + (slot - 4 - tw) / 2, 14, tabs[i], !on, EpdFontFamily::BOLD);
  }
  renderer.drawLine(8, 36, w - 8, 36, true);

  renderer.drawRect(6, 42, 46, h - 42 - kSimBottom, true);
  const char* icons[5] = {"MON", "ERN", "ID", "CHR", "LIN"};
  for (int i = 0; i < 5; ++i) {
    const int top = 50 + i * 52;
    if (top + 36 > h - kSimBottom) break;
    const bool on = i == activeIcon;
    if (on) renderer.fillRect(8, top, 42, 36, true);
    else renderer.drawRect(8, top, 42, 36, true);
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, icons[i]);
    renderer.drawText(SMALL_FONT_ID, 8 + (42 - tw) / 2, top + 8, icons[i], !on);
  }
}

void drawSimBottom(GfxRenderer& renderer, const char* left, const char* mid, const char* right, int lit) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  const int top = h - 78;
  renderer.drawLine(8, top, w - 8, top, true);
  const char* labels[3] = {left, mid, right};
  const int slot = (w - 16) / 3;
  for (int i = 0; i < 3; ++i) {
    const int x = 8 + i * slot;
    const bool on = i == lit;
    if (on) renderer.fillRect(x, top + 2, slot, 30, true);
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, labels[i], EpdFontFamily::BOLD);
    renderer.drawText(SMALL_FONT_ID, x + (slot - tw) / 2, top + 6, labels[i], !on, EpdFontFamily::BOLD);
    if (i > 0) renderer.drawLine(x, top + 4, x, top + 30, true);
  }
}

void drawSimFooter(GfxRenderer& renderer, const char* coords) {
  char date[16];
  formatFieldDate(date, sizeof(date));
  char line[48];
  std::snprintf(line, sizeof(line), "%s   %s", date, coords ? coords : "");
  renderer.drawText(SMALL_FONT_ID, 12, renderer.getScreenHeight() - 24, line, true);
  const char* mark = org();
  const int tw = renderer.getTextWidth(SMALL_FONT_ID, mark);
  renderer.drawText(SMALL_FONT_ID, renderer.getScreenWidth() - 12 - tw, renderer.getScreenHeight() - 24, mark, true,
                    EpdFontFamily::BOLD);
}

void drawProgressScreen(GfxRenderer& renderer, const char* label, int progress) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  renderer.drawCenteredText(UI_12_FONT_ID, h * 42 / 100, label, true, EpdFontFamily::BOLD);
  const int left = w * 22 / 100;
  const int right = w * 78 / 100;
  const int top = h * 48 / 100;
  renderer.drawRect(left, top, right - left, 16, true);
  if (progress < 0) progress = 0;
  if (progress > 8) progress = 8;
  const int fill = (right - left - 4) * progress / 8;
  if (fill > 0) renderer.fillRect(left + 2, top + 2, fill, 12, true);
}

void drawReaderHudMark(GfxRenderer& renderer) {
  const int h = renderer.getScreenHeight();
  renderer.drawLine(8, h - 40, renderer.getScreenWidth() - 8, h - 40, true);
  renderer.drawText(SMALL_FONT_ID, 10, h - 24, org(), true, EpdFontFamily::BOLD);
}

void drawReaderListChrome(GfxRenderer& renderer, const char* title, const char* const* rows, int count, int selected,
                          const char* footer) {
  renderer.clearScreen();
  drawHeader(renderer, title, org());
  const int h = 32;
  int start = 0;
  const int vis = (renderer.getScreenHeight() - 90) / h;
  if (selected >= vis) start = selected - vis + 1;
  if (count <= 0) {
    renderer.drawCenteredText(UI_10_FONT_ID, renderer.getScreenHeight() / 2, t("EMPTY", "KOSONG"));
  }
  for (int i = start; i < count; ++i) {
    const int y = 54 + (i - start) * h;
    if (y + h > renderer.getScreenHeight() - 40) break;
    drawInvertedRow(renderer, y, h, rows[i], i == selected);
  }
  drawFooter(renderer, footer);
}

}  // namespace tempad
