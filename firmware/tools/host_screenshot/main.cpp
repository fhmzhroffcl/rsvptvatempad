#include <builtinFonts/all.h>

#include <cstdio>
#include <string>

#include "GfxRenderer.h"
#include "HalStorage.h"
#include "MappedInputManager.h"
#include "RecentBooksStore.h"
#include "fontIds.h"
#include "tempad/TemPadBrand.h"
#include "tempad/TemPadState.h"
#include "tempad/TemPadStats.h"
#include "tempad/activities/TemPadApps.h"
#include "tempad/activities/TemPadHomeActivity.h"
#include "tempad/activities/TemPadRsvpActivity.h"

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

void dump(const GfxRenderer& renderer, const std::string& dir, const char* name) {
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
  tva.render(RenderLock{});
  dump(renderer, out, (std::string("tva-sim") + suffix).c_str());

  TemPadGuideActivity guide(renderer, input);
  guide.onEnter();
  guide.render(RenderLock{});
  dump(renderer, out, (std::string("guidebook") + suffix).c_str());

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

  capture(480, 800, out, "-x4-480x800", false);
  capture(528, 792, out, "-x3-528x792", false);
  capture(480, 800, out, "-x4pro-touch-480x800", true);

  tempad::toggleLang();
  GfxRenderer bm(480, 800);
  loadFonts(bm);
  MappedInputManager input;
  TemPadSettingsActivity settings(bm, input);
  settings.onEnter();
  settings.render(RenderLock{});
  dump(bm, out, "settings-bm-x4-480x800");
  tempad::toggleLang();
  return 0;
}
