#include "TemPadTvaView.h"

#include <GfxRenderer.h>

#include <cstdio>
#include <cstring>

#include "TemPadChrome.h"
#include "TemPadL10n.h"
#include "TemPadTva.h"
#include "fontIds.h"

namespace tempad {
namespace {

int tabFor(TvaScreen screen) {
  if (screen == TvaScreen::Guide || screen == TvaScreen::Download) return 1;
  if (screen == TvaScreen::Archive) return 2;
  return 0;
}

int iconFor(TvaScreen screen) {
  switch (screen) {
    case TvaScreen::Lineup:
      return 1;
    case TvaScreen::Identity:
      return 2;
    case TvaScreen::Chrono:
      return 3;
    case TvaScreen::Timeline:
      return 4;
    default:
      return 0;
  }
}

void clipText(GfxRenderer& renderer, int font, int x, int y, int maxW, const char* text, bool black = true) {
  if (!text) return;
  char buf[48];
  std::snprintf(buf, sizeof(buf), "%s", text);
  while (buf[0] && renderer.getTextWidth(font, buf) > maxW) {
    const size_t n = std::strlen(buf);
    if (n == 0) break;
    buf[n - 1] = 0;
  }
  renderer.drawText(font, x, y, buf, black);
}

void drawMonitor(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  const EarthRecord& earth = sim.current();
  renderer.drawText(UI_10_FONT_ID, 58, 42, t("SELECT PROGRAM", "PILIH PROGRAM"), true, EpdFontFamily::BOLD);
  const char* filters[3] = {"MCU", "COMICS", "PRUNED"};
  int filterX = w - 10;
  for (int i = 2; i >= 0; --i) {
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, filters[i]);
    filterX -= tw;
    renderer.drawText(SMALL_FONT_ID, filterX, 68, filters[i], true);
    const bool on = (i == 0 && sim.filter == EarthFilter::Mcu) || (i == 1 && sim.filter == EarthFilter::Comics) ||
                    (i == 2 && sim.filter == EarthFilter::Pruned);
    if (on) renderer.drawLine(filterX, 86, filterX + tw, 86, true);
    filterX -= 12;
  }
  const char* programs[5] = {
      t("1  EARTH MONITOR", "1  MONITOR BUMI"), t("2  CONFIRM IDENTITY", "2  SAHKAN IDENTITI"),
      t("3  CHRONOMONITOR", "3  KRONOMONITOR"), t("4  EARTH LINEUP", "4  BARISAN BUMI"),
      t("5  GUIDEBOOK", "5  BUKU PANDUAN")};
  for (int i = 0; i < 5; ++i) {
    const int y = 94 + i * kSmallLine;
    if (i == sim.program) {
      char marked[40];
      std::snprintf(marked, sizeof(marked), "[ %s ]", programs[i]);
      renderer.drawText(SMALL_FONT_ID, 58, y, marked, true, EpdFontFamily::BOLD);
      renderer.drawLine(58, y + 18, 58 + renderer.getTextWidth(SMALL_FONT_ID, marked), y + 18, true);
    } else {
      renderer.drawText(SMALL_FONT_ID, 58, y, programs[i], true);
    }
  }

  const int boxTop = 210;
  const int boxBot = h - kSimBottom - 8;
  const int split = w * 54 / 100;
  renderer.drawRect(56, boxTop, split - 60, boxBot - boxTop, true);
  renderer.drawRect(split, 100, w - split - 8, boxBot - 100, true);

  char coords[32];
  earthCoordinates(earth, coords, sizeof(coords));
  char variance[16];
  std::snprintf(variance, sizeof(variance), "%d VE", earthVariance(earth));
  int y = boxTop + 6;
  const int textW = split - 72;
  const int nameLines = renderer.getTextWidth(SMALL_FONT_ID, earth.designation) > textW ? 2 : 1;
  drawWrapped(renderer, SMALL_FONT_ID, 62, y, textW, kSmallLine, nameLines, earth.designation);
  y += kSmallLine * nameLines;
  clipText(renderer, SMALL_FONT_ID, 62, y, textW, earthName(earth));
  y += kSmallLine;
  char status[40];
  std::snprintf(status, sizeof(status), "%s  %s", t("STATUS", "STATUS"), statusLabel(sim.statusOf(sim.catalogIndex())));
  clipText(renderer, SMALL_FONT_ID, 62, y, textW, status);
  y += kSmallLine;
  drawWrapped(renderer, SMALL_FONT_ID, 62, y, textW, kSmallLine, 2, earthSource(earth));
  y += kSmallLine * 2;
  const int noteLines = (boxBot - 8 - kSmallLine * 3 - y) / kSmallLine;
  drawWrapped(renderer, SMALL_FONT_ID, 62, y, textW, kSmallLine, noteLines > 1 ? noteLines : 1, earthNexus(earth));
  y = boxBot - 8 - kSmallLine * 3;
  renderer.drawText(SMALL_FONT_ID, 62, y, t("COORDINATES", "KOORDINAT"), true);
  y += kSmallLine;
  renderer.drawText(SMALL_FONT_ID, 62, y, coords, true);
  y += kSmallLine;
  char line[48];
  std::snprintf(line, sizeof(line), "%s  %s", t("VARIANCE", "VARIASI"), variance);
  renderer.drawText(SMALL_FONT_ID, 62, y, line, true);
  if (sim.lastEvent && sim.lastEvent[0]) {
    renderer.drawText(SMALL_FONT_ID, 62, boxBot - 8 - kSmallLine * 4, sim.lastEvent, true, EpdFontFamily::BOLD);
  }

  const int cx = (split + w - 8) / 2;
  const int cy = (100 + boxBot) / 2 - 8;
  int radius = (w - split) / 2 - 16;
  if (radius > (boxBot - 100) / 2 - 24) radius = (boxBot - 100) / 2 - 24;
  drawGlobe(renderer, cx, cy, radius, sim.globeStep, earth.globeSeed);
  drawWrapped(renderer, SMALL_FONT_ID, split + 6, boxBot - 46, w - split - 16, kSmallLine, 2, earth.designation);
}

void drawLineup(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  renderer.drawText(UI_10_FONT_ID, 58, 44, t("EARTH LINEUP", "BARISAN BUMI"), true, EpdFontFamily::BOLD);
  const int shown = 3;
  const int slot = (w - 56) / shown;
  for (int i = 0; i < shown; ++i) {
    const int n = sim.filterCount() > 0 ? sim.filterCount() : 1;
    const int filterIndex = (sim.selected + n - 1 + i) % n;
    const int index = sim.catalogAtFilter(filterIndex);
    const EarthRecord& earth = earthAt(index < 0 ? 0 : index);
    const int cx = 50 + slot * i + slot / 2;
    drawGlobe(renderer, cx, 140, 32, sim.globeStep + i, earth.globeSeed);
    const bool on = filterIndex == sim.selected;
    const int tw = renderer.getTextWidth(SMALL_FONT_ID, earth.designation);
    renderer.drawText(SMALL_FONT_ID, cx - tw / 2, 188, earth.designation, true, on ? EpdFontFamily::BOLD : EpdFontFamily::REGULAR);
    if (on) renderer.drawLine(cx - tw / 2, 208, cx + tw / 2, 208, true);
    const char* st = statusLabel(sim.statusOf(index < 0 ? 0 : index));
    const int sw = renderer.getTextWidth(SMALL_FONT_ID, st);
    renderer.drawText(SMALL_FONT_ID, cx - sw / 2, 214, st, true);
  }
  const EarthRecord& earth = sim.current();
  char line[80];
  std::snprintf(line, sizeof(line), "%s  //  %s", earthName(earth), earth.designation);
  clipText(renderer, SMALL_FONT_ID, 58, 248, w - 70, line);
  drawWrapped(renderer, SMALL_FONT_ID, 58, 272, w - 70, kSmallLine, 6, earthNexus(earth));
}

void drawArchive(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  renderer.drawText(UI_10_FONT_ID, 58, 44, t("PRUNED EARTHS", "BUMI DIPANGKAS"), true, EpdFontFamily::BOLD);
  const int n = sim.filterCount();
  int y = 74;
  if (n <= 0) {
    renderer.drawText(SMALL_FONT_ID, 50, y, t("NO PRUNED EARTHS", "TIADA BUMI DIPANGKAS"), true);
    return;
  }
  int start = sim.selected - 4;
  if (start < 0) start = 0;
  for (int i = start; i < n; ++i) {
    if (y + kSmallLine > renderer.getScreenHeight() - kSimBottom - 8) break;
    const int catalog = sim.catalogAtFilter(i);
    char line[56];
    std::snprintf(line, sizeof(line), "%s  %s  %s", earthAt(catalog).designation, earthName(earthAt(catalog)),
                  statusLabel(sim.statusOf(catalog)));
    if (i == sim.selected) {
      char marked[64];
      std::snprintf(marked, sizeof(marked), "[ %s ]", line);
      clipText(renderer, SMALL_FONT_ID, 58, y, w - 70, marked);
      renderer.drawLine(58, y + 18, w - 16, y + 18, true);
    } else {
      clipText(renderer, SMALL_FONT_ID, 58, y, w - 70, line);
    }
    y += kSmallLine;
  }
}

void drawIncursion(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  int a = 0;
  int b = 1;
  sim.incursionPair(a, b);
  renderer.fillRect(56, 44, w - 64, 24, true);
  const char* warn = t("WARNING: COLLISION DETECTED", "AMARAN: PERLANGGARAN DIKESAN");
  const int tw = renderer.getTextWidth(SMALL_FONT_ID, warn, EpdFontFamily::BOLD);
  renderer.drawText(SMALL_FONT_ID, (w + 40 - tw) / 2, 48, warn, false, EpdFontFamily::BOLD);

  const int cy = h / 2 - 10;
  const int r = 46;
  const int left = w * 34 / 100;
  const int right = w * 72 / 100;
  drawGlobe(renderer, left, cy, r, sim.globeStep, earthAt(a).globeSeed);
  drawGlobe(renderer, right, cy, r, sim.globeStep + 3, earthAt(b).globeSeed);
  for (int i = -2; i <= 2; ++i) {
    renderer.drawLine(left + r, cy + i * 8, right - r, cy - i * 6, true);
  }
  const int aw = renderer.getTextWidth(SMALL_FONT_ID, earthAt(a).designation, EpdFontFamily::BOLD);
  const int bw = renderer.getTextWidth(SMALL_FONT_ID, earthAt(b).designation, EpdFontFamily::BOLD);
  renderer.drawText(SMALL_FONT_ID, left - aw / 2, cy + r + 10, earthAt(a).designation, true, EpdFontFamily::BOLD);
  renderer.drawText(SMALL_FONT_ID, right - bw / 2, cy + r + 10, earthAt(b).designation, true, EpdFontFamily::BOLD);
}

void dashed(GfxRenderer& renderer, int x1, int y1, int x2, int y2) {
  const int dx = x2 - x1;
  const int dy = y2 - y1;
  const int steps = 8;
  for (int i = 0; i < steps; i += 2) {
    const int ax = x1 + dx * i / steps;
    const int ay = y1 + dy * i / steps;
    const int bx = x1 + dx * (i + 1) / steps;
    const int by = y1 + dy * (i + 1) / steps;
    renderer.drawLine(ax, ay, bx, by, true);
  }
}

bool earthLost(const TvaSim& sim, int index) {
  const EarthRecord& earth = earthAt(index);
  if (earth.sacred) return false;
  const EarthStatus st = sim.statusOf(index);
  return st == EarthStatus::Pruned || st == EarthStatus::Destroyed;
}

void strokeCurve(GfxRenderer& renderer, int x0, int y0, int x1, int y1, int x2, int y2, int x3, int y3, int width) {
  int px = x0;
  int py = y0;
  for (int step = 1; step <= 10; ++step) {
    const float t = step / 10.f;
    const float u = 1.f - t;
    const int x = static_cast<int>(u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3);
    const int y = static_cast<int>(u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3);
    renderer.drawLine(px, py, x, y, width, true);
    px = x;
    py = y;
  }
}

void drawTimeline(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  renderer.drawText(SMALL_FONT_ID, 58, 42, t("TIME DOOR  //  SACRED TIMELINE", "PINTU MASA  //  GARIS MASA SUCI"), true,
                    EpdFontFamily::BOLD);
  const char* doom = "2026 DOOMSDAY";
  const int doomW = renderer.getTextWidth(SMALL_FONT_ID, doom);
  renderer.drawText(SMALL_FONT_ID, w - 8 - doomW, 64, doom, true);

  const int detailTop = h - kSimBottom - 78;
  const int baseY = detailTop - 10;
  const int trunkTop = 120;
  const int trunkX = w / 2 + 8;
  strokeCurve(renderer, trunkX, baseY, trunkX - 6, (baseY + trunkTop) / 2 + 40, trunkX + 6, (baseY + trunkTop) / 2 - 20,
              trunkX, trunkTop, 3);

  renderer.drawText(SMALL_FONT_ID, 58, baseY - 24, "2012 ENDGAME", true);
  renderer.drawLine(150, baseY - 16, trunkX - 8, baseY - 16, true);
  renderer.drawText(SMALL_FONT_ID, 58, (baseY + trunkTop) / 2, "2022 MULTIVERSE", true);

  struct Mark {
    int x;
    int y;
    int wdt;
  };
  Mark marks[8];
  int markCount = 0;
  auto fits = [&](int x, int y, int wdt) {
    if (x < 56 || x + wdt > w - 6 || y < 86 || y + 20 > detailTop - 4) return false;
    for (int i = 0; i < markCount; ++i) {
      const bool apart = x + wdt + 4 <= marks[i].x || marks[i].x + marks[i].wdt + 4 <= x || y + 22 <= marks[i].y ||
                         marks[i].y + 22 <= y;
      if (!apart) return false;
    }
    return true;
  };

  int selY = trunkTop;
  const int selected = sim.catalogIndex();
  for (int pass = 0; pass < 2; ++pass) {
    for (int i = 0; i < kEarthCount; ++i) {
      const bool on = i == selected;
      if ((pass == 0 && on) || (pass == 1 && !on)) continue;
      const int side = (i % 2 == 0) ? -1 : 1;
      const int lane = 18 + (i % 6) * 10;
      const int startY = baseY - 12 - (i % 10) * ((baseY - trunkTop - 24) / 12);
      const bool lost = earthLost(sim, i);
      const int endX = trunkX + side * (lane + 24);
      int endY = lost ? trunkTop + 40 + (i % 4) * 18 : trunkTop + 10;
      const int midX = trunkX + side * lane;
      const int midY = startY - 24;
      int cutX = endX;
      int cutY = endY;
      if (lost) {
        cutX = trunkX + (endX - trunkX) * 62 / 100;
        cutY = startY + (endY - startY) * 62 / 100;
      }
      strokeCurve(renderer, trunkX, startY, midX, midY, cutX, cutY + 16, cutX, cutY, on ? 3 : 1);
      if (lost) {
        renderer.drawLine(cutX - 4, cutY - 4, cutX + 4, cutY + 4, true);
        renderer.drawLine(cutX - 4, cutY + 4, cutX + 4, cutY - 4, true);
      }
      if (on) selY = cutY;
    }
  }

  auto place = [&](const char* label, int side, int anchorY, bool invert) {
    char shown[28];
    std::snprintf(shown, sizeof(shown), "%s", label ? label : "");
    const int maxLabel = (w - 72) / 2;
    while (shown[0] && renderer.getTextWidth(SMALL_FONT_ID, shown, invert ? EpdFontFamily::BOLD : EpdFontFamily::REGULAR) > maxLabel) {
      shown[std::strlen(shown) - 1] = 0;
    }
    label = shown;
    const int labelW = renderer.getTextWidth(SMALL_FONT_ID, label, invert ? EpdFontFamily::BOLD : EpdFontFamily::REGULAR);
    int lx = side < 0 ? 58 : w - 8 - labelW;
    int ly = anchorY;
    for (int n = 0; n < 12; ++n) {
      if (fits(lx, ly, labelW)) break;
      ly += (n % 2 == 0) ? 24 : -24;
      if (ly < 88) ly = 88;
    }
    if (!fits(lx, ly, labelW)) return;
    if (invert) {
      renderer.fillRect(lx - 2, ly - 1, labelW + 4, 22, true);
      renderer.drawText(SMALL_FONT_ID, lx, ly, label, false, EpdFontFamily::BOLD);
    } else {
      renderer.fillRect(lx - 1, ly, labelW + 2, 20, false);
      renderer.drawText(SMALL_FONT_ID, lx, ly, label, true);
    }
    if (markCount < 8) marks[markCount++] = {lx, ly, labelW};
  };

  place(earthAt(selected).designation, (selected % 2 == 0) ? -1 : 1, selY - 8, true);
  int placed = 0;
  for (int step = 1; step < kEarthCount && placed < 4; ++step) {
    const int i = (selected + step * 11) % kEarthCount;
    if (i == selected) continue;
    const char* des = earthAt(i).designation;
    const char* label = (des[0] == 'E' && des[5] == '-') ? des + 6 : earthName(earthAt(i));
    const int side = (i % 2 == 0) ? -1 : 1;
    const int anchor = trunkTop + 28 + (i % 7) * 36;
    const int before = markCount;
    place(label, side, anchor, false);
    if (markCount > before) placed++;
  }

  if (!sim.isFieldPruned(3)) {
    const int cy = trunkTop - 10;
    const int left = trunkX - 16;
    const int right = trunkX + 22;
    drawCircle(renderer, left, cy, 7, true);
    drawCircle(renderer, right, cy, 7, true);
    for (int i = -1; i <= 1; ++i) renderer.drawLine(left + 7, cy + i * 3, right - 7, cy - i * 3, true);
  }

  renderer.drawRect(56, detailTop, w - 64, 70, true);
  const EarthRecord& earth = sim.current();
  char head[64];
  std::snprintf(head, sizeof(head), "%s  %s", earth.designation, statusLabel(sim.statusOf(sim.catalogIndex())));
  clipText(renderer, SMALL_FONT_ID, 62, detailTop + 4, w - 76, head);
  drawWrapped(renderer, SMALL_FONT_ID, 62, detailTop + 26, w - 76, kSmallLine, 2, earthNexus(earth));
}

void drawGuide(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const GuideEntry& entry = guideAt(sim.guideIndex);
  renderer.drawText(UI_10_FONT_ID, 58, 44, t("TVA GUIDEBOOK", "BUKU PANDUAN PVM"), true, EpdFontFamily::BOLD);
  drawWrapped(renderer, SMALL_FONT_ID, 58, 74, w - 70, kSmallLine, 2, isBm() ? entry.titleBm : entry.titleEn);
  drawWrapped(renderer, SMALL_FONT_ID, 58, 122, w - 70, kSmallLine, 14, isBm() ? entry.bodyBm : entry.bodyEn);
  char page[16];
  std::snprintf(page, sizeof(page), "%d / %d", sim.guideIndex + 1, kGuideCount);
  renderer.drawText(SMALL_FONT_ID, 58, renderer.getScreenHeight() - kSimBottom - 24, page, true);
}

void drawIdentity(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  const EarthRecord& earth = sim.current();
  renderer.drawRect(56, 48, w - 66, h - kSimBottom - 60, true);
  renderer.drawText(UI_10_FONT_ID, 66, 58, t("CONFIRM IDENTITY", "SAHKAN IDENTITI"), true, EpdFontFamily::BOLD);
  renderer.drawText(UI_10_FONT_ID, 66, 86, t("VARIANT DETECTED", "VARIAN DIKESAN"), true, EpdFontFamily::BOLD);
  drawGlobe(renderer, 116, 190, 40, sim.globeStep, earth.globeSeed);
  clipText(renderer, UI_10_FONT_ID, 170, 140, w - 186, earth.designation);
  clipText(renderer, SMALL_FONT_ID, 170, 168, w - 186, earthName(earth));
  clipText(renderer, SMALL_FONT_ID, 170, 192, w - 186, statusLabel(sim.statusOf(sim.catalogIndex())));
  drawWrapped(renderer, SMALL_FONT_ID, 66, 250, w - 86, kSmallLine, 3, earthSource(earth));
  char file[24];
  std::snprintf(file, sizeof(file), "FILE  TVA-%d", earth.globeSeed);
  renderer.drawText(SMALL_FONT_ID, 66, 322, file, true);
  drawWrapped(renderer, SMALL_FONT_ID, 66, 348, w - 86, kSmallLine, 5, earthNexus(earth));
}

void drawChrono(GfxRenderer& renderer, const TvaSim& sim) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  renderer.fillRect(56, 44, w - 64, 24, true);
  char banner[48];
  std::snprintf(banner, sizeof(banner), "LINE IMMINENT    %s", t("REDLINE IMMINENT", "GARIS MERAH HAMPIR"));
  const int tw = renderer.getTextWidth(SMALL_FONT_ID, banner, EpdFontFamily::BOLD);
  renderer.drawText(SMALL_FONT_ID, (w + 48 - tw) / 2, 46, banner, false, EpdFontFamily::BOLD);
  renderer.drawText(UI_12_FONT_ID, 60, 76, "1.95", true, EpdFontFamily::BOLD);
  renderer.drawText(SMALL_FONT_ID, 60, 112, "UNITS", true);

  const int left = 60;
  const int right = w - 16;
  const int top = 120;
  const int base = h - kSimBottom - 48;
  renderer.drawRect(left, top, right - left, base - top, true);
  renderer.drawLine(left + 8, base - 8, right - 8, base - 8, true);
  int x = left + 10;
  int prevY = base - 18;
  int step = 0;
  const int seed = sim.current().globeSeed;
  const int span = base - top - 28;
  const int steps = (right - left - 28) / 16;
  while (x < right - 16) {
    const int climb = steps > 0 ? (step * span) / steps : 0;
    int y = base - 16 - climb + ((step * 5 + seed + sim.globeStep) % 11) - 5;
    if (y < top + 6) y = top + 6;
    if (y > base - 10) y = base - 10;
    renderer.drawLine(x, prevY, x + 16, y, true);
    prevY = y;
    x += 16;
    step++;
  }
  renderer.drawText(SMALL_FONT_ID, 60, base + 8, "TIMELINE MAG: 03.55.8671.1122", true);
  renderer.drawText(SMALL_FONT_ID, 60, base + 30, "TIMELINE SEGMENT: 617.432", true);
}

void drawAlert(GfxRenderer& renderer, bool lit) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  const int left = w * 22 / 100;
  const int right = w * 86 / 100;
  const int top = h * 40 / 100;
  const int bot = top + 36;
  if (lit) {
    renderer.fillRect(left, top, right - left, bot - top, true);
  } else {
    renderer.drawRect(left, top, right - left, bot - top, true);
  }
  const char* label = t("INCURSION ALERT", "AMARAN INKURSI");
  const int tw = renderer.getTextWidth(UI_10_FONT_ID, label, EpdFontFamily::BOLD);
  renderer.drawText(UI_10_FONT_ID, (left + right - tw) / 2, top + 10, label, !lit, EpdFontFamily::BOLD);
}

}  // namespace

void drawTvaSim(GfxRenderer& renderer, const TvaSim& sim, bool alertLit) {
  renderer.clearScreen();
  drawSimFrame(renderer, tabFor(sim.screen), iconFor(sim.screen));
  switch (sim.screen) {
    case TvaScreen::Search:
      drawProgressScreen(renderer, t("SEARCHING...", "MENCARI..."), sim.progress);
      break;
    case TvaScreen::Download:
      drawProgressScreen(renderer, t("DOWNLOADING", "MEMUAT TURUN"), sim.progress);
      break;
    case TvaScreen::Monitor:
      drawMonitor(renderer, sim);
      break;
    case TvaScreen::Lineup:
      drawLineup(renderer, sim);
      break;
    case TvaScreen::Archive:
      drawArchive(renderer, sim);
      break;
    case TvaScreen::Incursion:
      drawIncursion(renderer, sim);
      break;
    case TvaScreen::Timeline:
      drawTimeline(renderer, sim);
      break;
    case TvaScreen::Guide:
      drawGuide(renderer, sim);
      break;
    case TvaScreen::Identity:
      drawIdentity(renderer, sim);
      break;
    case TvaScreen::Chrono:
      drawChrono(renderer, sim);
      break;
  }
  if (sim.alertShowing && sim.screen != TvaScreen::Incursion) drawAlert(renderer, alertLit);

  if (sim.screen == TvaScreen::Guide) {
    drawSimBottom(renderer, t("< PREV", "< SEBELUM"), t("NEXT >", "SETERUS >"), t("OPEN IN RSVP", "BUKA RSVP"), 1);
  } else {
    drawSimBottom(renderer, t("PRUNE", "PANGKAS"), t("TIME DOOR", "PINTU MASA"), t("BACK TO REALITY", "KEMBALI"), 0);
  }
  char coords[32];
  earthCoordinates(sim.current(), coords, sizeof(coords));
  drawSimFooter(renderer, coords);
  renderer.displayBuffer();
}

}  // namespace tempad
