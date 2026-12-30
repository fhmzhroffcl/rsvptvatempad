#include <builtinFonts/all.h>

#include <cstdio>
#include <cstring>
#include <string>

#include "GfxRenderer.h"
#include "HalStorage.h"
#include "MappedInputManager.h"
#include "RecentBooksStore.h"
#include "fontIds.h"
#include "tempad/TemPadBrand.h"
#include "tempad/TemPadChrome.h"
#include "tempad/TemPadState.h"
#include "tempad/TemPadTva.h"
#include "tempad/TemPadStats.h"
#include "tempad/activities/TemPadApps.h"
#include "tempad/activities/TemPadHomeActivity.h"
#include "tempad/activities/TemPadRsvpActivity.h"

namespace tempad {
bool loadCjkFallback(GfxRenderer&) { return true; }
bool cjkPackReady() { return true; }
const char* cjkMissingMessage() { return "CHINESE FONT PACK MISSING"; }
void preferCjkFallback(GfxRenderer&, const char*) {}
}  // namespace tempad

namespace {
EpdFont smallFont(&ubuntu_8_regular);
EpdFontFamily smallFontFamily(8, &smallFont);
EpdFont ui10RegularFont(&ubuntu_10_regular);
EpdFont ui10BoldFont(&ubuntu_10_bold);
EpdFontFamily ui10FontFamily(10, &ui10RegularFont, &ui10BoldFont);
EpdFont ui12RegularFont(&ubuntu_12_regular);
EpdFont ui12BoldFont(&ubuntu_12_bold);
EpdFontFamily ui12FontFamily(12, &ui12RegularFont, &ui12BoldFont);
EpdFont readerRegular(&notosans_16_regular);
EpdFont readerBold(&notosans_16_bold);
EpdFontFamily readerFamily(16, &readerRegular, &readerBold);

void loadFonts(GfxRenderer& renderer) {
  renderer.insertFont(SMALL_FONT_ID, smallFontFamily);
  renderer.insertFont(UI_10_FONT_ID, ui10FontFamily);
  renderer.insertFont(UI_12_FONT_ID, ui12FontFamily);
  renderer.insertFont(NOTOSANS_16_FONT_ID, readerFamily);
}

int gLayoutFails = 0;

void dump(const GfxRenderer& renderer, const std::string& dir, const char* name) {
  gLayoutFails += renderer.checkTextLayout(name);
  const std::string path = dir + "/" + name + ".pgm";
  if (!renderer.savePgm(path.c_str())) std::fprintf(stderr, "failed %s\n", path.c_str());
  else std::printf("wrote %s\n", path.c_str());
}

void capture(int w, int h, const std::string& out, const char* suffix, bool touch) {
  GfxRenderer renderer(w, h);
  loadFonts(renderer);
  MappedInputManager input;
  input.touch = touch;

  tempad::drawBootSplash(renderer, 0);
  dump(renderer, out, (std::string("boot-a") + suffix).c_str());
  tempad::drawBootSplash(renderer, 1);
  dump(renderer, out, (std::string("boot-b") + suffix).c_str());
  tempad::drawBootSplash(renderer, 2);
  dump(renderer, out, (std::string("boot-c") + suffix).c_str());

  TemPadHomeActivity home(renderer, input);
  home.onEnter();
  home.render(RenderLock{});
  dump(renderer, out, (std::string("home") + suffix).c_str());

  TemPadBookPickerActivity library(renderer, input);
  library.onEnter();
  library.render(RenderLock{});
  dump(renderer, out, (std::string("library") + suffix).c_str());

  TemPadRsvpActivity rsvp(renderer, input, "/books/sacred-timeline.txt");
  rsvp.onEnter();
  rsvp.render(RenderLock{});
  dump(renderer, out, (std::string("rsvp") + suffix).c_str());

  TemPadTvaActivity tva(renderer, input);
  tva.onEnter();
  tva.preview(tempad::TvaScreen::Search, 4, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-search") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Monitor, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-sim") + suffix).c_str());
  dump(renderer, out, (std::string("tva-monitor") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Monitor, 0, true);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-alert") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Lineup, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-lineup") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Archive, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-archive") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Incursion, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-incursion") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Timeline, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-timeline") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Identity, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-identity") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Chrono, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-chrono") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Download, 5, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-download") + suffix).c_str());

  tva.preview(tempad::TvaScreen::Guide, 0, false);
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("guidebook") + suffix).c_str());

  const char* marks[] = {"SACRED TIMELINE  12%", "NEXUS PAGE  48%", "LOOM NOTE  81%"};
  tempad::drawReaderListChrome(renderer, "BOOKMARKS", marks, 3, 1, "OK JUMP   RIGHT RENAME/DELETE");
  dump(renderer, out, (std::string("bookmarks") + suffix).c_str());
  const char* chaps[] = {"01  THE SACRED TIMELINE", "02  NEXUS EVENT", "03  TIME DOOR"};
  tempad::drawReaderListChrome(renderer, "CHAPTERS", chaps, 3, 0, "LEFT PREV   RIGHT NEXT   OK JUMP");
  dump(renderer, out, (std::string("chapters") + suffix).c_str());

  renderer.clearScreen();
  renderer.drawCenteredText(UI_12_FONT_ID, renderer.getScreenHeight() / 2, "THE SACRED TIMELINE HOLDS.");
  tempad::drawReaderHudMark(renderer);
  renderer.drawText(SMALL_FONT_ID, 48, renderer.getScreenHeight() - 36, "CHAPTER  12 / 40   30%", true);
  renderer.displayBuffer();
  dump(renderer, out, (std::string("reader-hud") + suffix).c_str());

  TemPadStatsActivity stats(renderer, input);
  stats.onEnter();
  stats.render(RenderLock{});
  dump(renderer, out, (std::string("telemetry") + suffix).c_str());

  TemPadTimerActivity timer(renderer, input);
  timer.onEnter();
  timer.render(RenderLock{});
  dump(renderer, out, (std::string("focus-timer") + suffix).c_str());

  TemPadSprintActivity sprint(renderer, input);
  sprint.onEnter();
  sprint.render(RenderLock{});
  dump(renderer, out, (std::string("word-sprint") + suffix).c_str());

  TemPadSettingsActivity settings(renderer, input);
  settings.onEnter();
  settings.render(RenderLock{});
  dump(renderer, out, (std::string("settings") + suffix).c_str());
}
}  // namespace

int main(int argc, char** argv) {
  const char* sd = argc > 1 ? argv[1] : "firmware/tools/host_screenshot/sd";
  const char* out = argc > 2 ? argv[2] : "/tmp/tempad-shots";
  hostSetSdRoot(sd);
  tempad::loadState();
  tempad::loadStats();
  RECENT_BOOKS.books = {
      {"/books/sacred-timeline.txt", "Sacred Timeline", "O.B.", ""},
      {"/books/miss-minutes.txt", "Miss Minutes Handbook", "TVA", ""},
      {"/books/variant-notes.txt", "Variant Notes", "Loki", ""},
  };
  tempad::state().lastBook = "/books/sacred-timeline.txt";
  tempad::state().lastWord = 2;
  tempad::state().wpm = 320;
  tempad::state().chunkMode = 1;

  auto chinese = [&](int w, int h, const char* suffix) {
    GfxRenderer renderer(w, h);
    loadFonts(renderer);
    MappedInputManager input;
    RECENT_BOOKS.books = {
        {"/books/daodejing.txt", "道德经", "老子", ""},
        {"/books/analects.txt", "學而時習之", "孔子", ""},
    };
    TemPadBookPickerActivity library(renderer, input);
    library.onEnter();
    library.render(RenderLock{});
    dump(renderer, out, (std::string("chinese-library") + suffix).c_str());
    TemPadRsvpActivity rsvp(renderer, input, "/books/daodejing.txt");
    rsvp.onEnter();
    rsvp.render(RenderLock{});
    dump(renderer, out, (std::string("chinese-rsvp") + suffix).c_str());
    const char* chapters[] = {"道德经", "上善若水。", "學而時習之"};
    tempad::drawReaderListChrome(renderer, "目录", chapters, 3, 0, "LEFT PREV   RIGHT NEXT");
    dump(renderer, out, (std::string("chinese-chapters") + suffix).c_str());

    renderer.clearScreen();
    const char* page =
        "道可道，非常道。名可名，非常名。无名天地之始，有名万物之母。故常无欲，以观其妙；常有欲，以观其徼。"
        "此两者，同出而异名，同谓之玄。玄之又玄，众妙之门。天下皆知美之为美，斯恶已；皆知善之为善，斯不善已。"
        "故有无相生，难易相成，长短相形，高下相倾，音声相和，前后相随。是以圣人处无为之事，行不言之教。"
        "万物作焉而不辞，生而不有，为而不恃，功成而弗居。夫唯弗居，是以不去。";
    tempad::drawWrapped(renderer, NOTOSANS_16_FONT_ID, 16, 28, w - 32, 36, 18, page, true);
    dump(renderer, out, (std::string("chinese-reader") + suffix).c_str());
    const char* toc[] = {"第一章 道可道", "第二章 天下皆知美之为美", "第三章 不尚贤", "第四章 道冲", "第五章 天地不仁"};
    tempad::drawReaderListChrome(renderer, "目录", toc, 5, 1, "LEFT PREV   RIGHT NEXT");
    dump(renderer, out, (std::string("chinese-toc") + suffix).c_str());
  };
  chinese(480, 800, "-x4-480x800");
  chinese(528, 792, "-x3-528x792");

  capture(480, 800, out, "-x4-480x800", false);
  capture(528, 792, out, "-x3-528x792", false);
  capture(480, 800, out, "-x4pro-touch-480x800", true);

  int longestName = 0;
  int longestNote = 0;
  for (int i = 1; i < tempad::kEarthCount; ++i) {
    if (std::strlen(tempad::earthAt(i).designation) > std::strlen(tempad::earthAt(longestName).designation)) longestName = i;
    if (std::strlen(tempad::earthNexus(tempad::earthAt(i))) > std::strlen(tempad::earthNexus(tempad::earthAt(longestNote)))) {
      longestNote = i;
    }
  }
  auto stress = [&](int w, int h, const char* suffix) {
    GfxRenderer renderer(w, h);
    loadFonts(renderer);
    MappedInputManager input;
    TemPadTvaActivity tva(renderer, input);
    tva.onEnter();
    tva.selectEarth(longestName);
    tva.preview(tempad::TvaScreen::Monitor, 0, false);
    tva.render(RenderLock{});
    dump(renderer, out, (std::string("tva-monitor-long") + suffix).c_str());
    tva.selectEarth(longestName);
    tva.preview(tempad::TvaScreen::Timeline, 0, false);
    tva.render(RenderLock{});
    dump(renderer, out, (std::string("tva-timeline-long") + suffix).c_str());
  };
  stress(480, 800, "-x4-480x800");
  stress(528, 792, "-x3-528x792");

  tempad::toggleLang();
  tempad::state().language = tempad::Lang::Bm;
  capture(480, 800, out, "-bm-x4-480x800", false);
  capture(528, 792, out, "-bm-x3-528x792", false);
  stress(480, 800, "-bm-x4-480x800");
  stress(528, 792, "-bm-x3-528x792");
  tempad::toggleLang();
  tempad::state().language = tempad::Lang::En;
  if (gLayoutFails) {
    std::fprintf(stderr, "%d layout problems\n", gLayoutFails);
    return 1;
  }
  std::puts("layout check passed");
  return 0;
}
