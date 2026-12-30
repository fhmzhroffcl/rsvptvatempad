#include "TemPadApps.h"

#include <Arduino.h>
#include <GfxRenderer.h>
#include <HalClock.h>
#include <HalStorage.h>

#include <algorithm>
#include <cstdio>
#include <cstring>
#include <ctime>
#include <string>

#include "MappedInputManager.h"
#include "RecentBooksStore.h"
#include "activities/ActivityManager.h"
#include "fontIds.h"
#include "tempad/TemPadBrand.h"
#include "tempad/TemPadCjkFont.h"
#include "tempad/TemPadCjkText.h"
#include "tempad/TemPadChrome.h"
#include "tempad/TemPadL10n.h"
#include "tempad/TemPadState.h"
#include "tempad/TemPadStats.h"
#include "tempad/TemPadTvaView.h"
#include "tempad/activities/TemPadRsvpActivity.h"

TemPadListActivity::TemPadListActivity(const char* name, const char* titleEn, const char* titleBm, GfxRenderer& renderer,
                                       MappedInputManager& mappedInput)
    : Activity(name, renderer, mappedInput), titleEn(titleEn), titleBm(titleBm) {}

void TemPadListActivity::onEnter() {
  Activity::onEnter();
  rebuild();
  requestUpdate();
}

void TemPadListActivity::loop() {
  const int n = static_cast<int>(rows.size());
  if (n <= 0) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Back)) finish();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Up) ||
      mappedInput.wasReleased(MappedInputManager::Button::Left)) {
    selected = (selected + n - 1) % n;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down) ||
      mappedInput.wasReleased(MappedInputManager::Button::Right)) {
    selected = (selected + 1) % n;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    activate(selected);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    finish();
    return;
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    int row = 0;
    if (tempad::hitRow(tx, ty, 54, tempad::rowHeight(mappedInput), n, row)) activate(row);
    else if (ty < 48) finish();
  }
}

void TemPadListActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t(titleEn, titleBm));
  bool sawCjk = false;
  for (const auto& row : rows) {
    if (tempad::cjk::containsCjk(row.c_str())) {
      sawCjk = true;
      tempad::ensureUiCjkFallback(renderer, UI_10_FONT_ID, row.c_str());
    }
  }
  if (sawCjk && !tempad::cjkPackReady()) {
    renderer.drawText(SMALL_FONT_ID, 12, 48, tempad::cjkMissingMessage(), true);
  }
  const int h = tempad::rowHeight(mappedInput);
  const int n = static_cast<int>(rows.size());
  int start = 0;
  const int vis = std::max(1, (renderer.getScreenHeight() - 84) / h);
  if (selected >= vis) start = selected - vis + 1;
  for (int i = start; i < n; ++i) {
    const int y = 54 + (i - start) * h;
    if (y + h > renderer.getScreenHeight() - 52) break;
    tempad::drawInvertedRow(renderer, y, h, rows[static_cast<size_t>(i)].c_str(), i == selected);
  }
  if (n == 0) renderer.drawCenteredText(UI_10_FONT_ID, renderer.getScreenHeight() / 2, tempad::t("EMPTY", "KOSONG"));
  tempad::drawFooter(renderer, tempad::t("UP/DOWN  CONFIRM  BACK", "ATAS/BAWAH  SAH  KEMBALI"));
  renderer.displayBuffer();
}

TemPadBookPickerActivity::TemPadBookPickerActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
    : TemPadListActivity("TemPadPick", "OPEN IN RSVP", "BUKA DALAM RSVP", renderer, mappedInput) {}

void TemPadBookPickerActivity::rebuild() {
  rows.clear();
  paths.clear();
  if (!tempad::state().lastBook.empty()) {
    paths.push_back(tempad::state().lastBook);
    rows.push_back(std::string(tempad::t("RESUME  ", "SAMBUNG  ")) + tempad::state().lastBook);
  }
  for (const auto& book : RECENT_BOOKS.getBooks()) {
    if (book.path == tempad::state().lastBook) continue;
    paths.push_back(book.path);
    rows.push_back(book.title.empty() ? book.path : book.title);
  }
}

void TemPadBookPickerActivity::activate(int index) {
  if (index < 0 || index >= static_cast<int>(paths.size())) return;
  activityManager.replaceActivity(std::make_unique<TemPadRsvpActivity>(renderer, mappedInput, paths[static_cast<size_t>(index)]));
}

void TemPadTvaActivity::onEnter() {
  Activity::onEnter();
  sim.begin(millis());
  sim.reducedMotion = tempad::state().reducedMotion;
  lastTickMs = millis();
  requestUpdate();
}

void TemPadTvaActivity::preview(tempad::TvaScreen screen, int progress, bool alert) {
  sim.preview(screen, progress, alert);
}

void TemPadTvaActivity::selectEarth(int catalogIndex) { sim.selectCatalog(catalogIndex); }

static void openProgram(tempad::TvaSim& sim) {
  switch (sim.program) {
    case 1:
      sim.open(tempad::TvaScreen::Identity);
      break;
    case 2:
      sim.open(tempad::TvaScreen::Chrono);
      break;
    case 3:
      sim.open(tempad::TvaScreen::Lineup);
      break;
    case 4:
      sim.open(tempad::TvaScreen::Download);
      sim.progress = 0;
      break;
    default:
      sim.open(tempad::TvaScreen::Monitor);
      break;
  }
}

void TemPadTvaActivity::loop() {
  const unsigned long now = millis();
  const tempad::TvaScreen before = sim.screen;
  const bool alertBefore = sim.alertShowing;
  const int progressBefore = sim.progress;
  sim.tick(now);
  if (sim.screen != before || sim.progress != progressBefore || sim.alertShowing != alertBefore) requestUpdate();
  if (sim.alertShowing && now - lastTickMs >= 700) {
    alertLit = !alertLit;
    lastTickMs = now;
    requestUpdate();
  } else if (!sim.reducedMotion && sim.screen != tempad::TvaScreen::Search && sim.screen != tempad::TvaScreen::Download &&
             now - lastTickMs >= 160) {
    sim.stepAnim();
    lastTickMs = now;
    requestUpdate();
  }
  if (sim.exitRequested) {
    finish();
    return;
  }

  if (mappedInput.wasLongPressed(MappedInputManager::Button::Back, 700)) {
    tempad::toggleLang();
    tempad::state().language = tempad::lang();
    tempad::saveState();
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    if (sim.alertShowing) sim.dismissAlert();
    else if (sim.screen == tempad::TvaScreen::Incursion) sim.open(tempad::TvaScreen::Monitor);
    else if (sim.screen != tempad::TvaScreen::Monitor && sim.screen != tempad::TvaScreen::Search) {
      sim.open(tempad::TvaScreen::Monitor);
    } else {
      finish();
      return;
    }
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::PageForward)) {
    if (sim.screen == tempad::TvaScreen::Guide || sim.screen == tempad::TvaScreen::Download) sim.openArchive();
    else {
      sim.open(tempad::TvaScreen::Download);
      sim.progress = 0;
    }
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::PageBack)) {
    if (sim.screen == tempad::TvaScreen::Archive) sim.open(tempad::TvaScreen::Monitor);
    else sim.openArchive();
    requestUpdate();
    return;
  }

  if (sim.alertShowing) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Confirm) ||
        mappedInput.wasReleased(MappedInputManager::Button::Right)) {
      sim.openIncursion();
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Left)) {
      sim.dismissAlert();
      requestUpdate();
      return;
    }
  }
  if (sim.screen == tempad::TvaScreen::Incursion &&
      mappedInput.wasReleased(MappedInputManager::Button::Left)) {
    sim.open(tempad::TvaScreen::Monitor);
    requestUpdate();
    return;
  }
  if (mappedInput.wasLongPressed(MappedInputManager::Button::Down, 700)) {
    sim.cycleFilter();
    requestUpdate();
    return;
  }

  if (sim.screen == tempad::TvaScreen::Guide) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Right) ||
        mappedInput.wasReleased(MappedInputManager::Button::Down) ||
        mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
      sim.stepGuide(1);
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Left) ||
        mappedInput.wasReleased(MappedInputManager::Button::Up)) {
      sim.stepGuide(-1);
      requestUpdate();
      return;
    }
  } else if (sim.screen == tempad::TvaScreen::Monitor) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Up)) {
      sim.program = (sim.program + 4) % 5;
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Down)) {
      sim.program = (sim.program + 1) % 5;
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
      openProgram(sim);
      requestUpdate();
      return;
    }
  } else if (sim.screen != tempad::TvaScreen::Search && sim.screen != tempad::TvaScreen::Download) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Up) ||
        mappedInput.wasReleased(MappedInputManager::Button::Left)) {
      if (sim.screen == tempad::TvaScreen::Timeline) sim.stepCatalog(-1);
      else sim.stepEarth(-1);
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Down) ||
        mappedInput.wasReleased(MappedInputManager::Button::Right)) {
      if (sim.screen == tempad::TvaScreen::Timeline) sim.stepCatalog(1);
      else sim.stepEarth(1);
      requestUpdate();
      return;
    }
    if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
      if (sim.screen == tempad::TvaScreen::Incursion) sim.open(tempad::TvaScreen::Monitor);
      else sim.pruneSelected();
      requestUpdate();
      return;
    }
  }

  if (sim.screen == tempad::TvaScreen::Monitor &&
      (mappedInput.wasReleased(MappedInputManager::Button::Left) ||
       mappedInput.wasReleased(MappedInputManager::Button::Right))) {
    sim.stepEarth(mappedInput.wasReleased(MappedInputManager::Button::Right) ? 1 : -1);
    requestUpdate();
    return;
  }

  if (mappedInput.hasTouch()) {
    const auto swipe = mappedInput.wasSwipe();
    if (swipe == MappedInputManager::SwipeDir::Left) {
      sim.stepEarth(1);
      requestUpdate();
      return;
    }
    if (swipe == MappedInputManager::SwipeDir::Right) {
      sim.stepEarth(-1);
      requestUpdate();
      return;
    }
    int tx = 0, ty = 0;
    if (mappedInput.wasScreenTapped(tx, ty)) {
      const int w = renderer.getScreenWidth();
      const int h = renderer.getScreenHeight();
      if (sim.alertShowing && ty > h * 40 / 100 && ty < h * 40 / 100 + 36) {
        sim.openIncursion();
      } else if (ty < 36 && tx > 48) {
        const int tab = (tx - 48) / ((w - 56) / 3);
        if (tab <= 0) sim.open(tempad::TvaScreen::Monitor);
        else if (tab == 1) {
          sim.open(tempad::TvaScreen::Download);
          sim.progress = 0;
        } else sim.openArchive();
      } else if (tx < 52 && ty > 42) {
        const int idx = (ty - 50) / 52;
        if (idx == 0) sim.open(tempad::TvaScreen::Monitor);
        else if (idx == 1) sim.open(tempad::TvaScreen::Lineup);
        else if (idx == 2) sim.open(tempad::TvaScreen::Identity);
        else if (idx == 3) sim.open(tempad::TvaScreen::Chrono);
        else if (idx == 4) sim.openTimeDoor();
      } else if (ty > h - 78) {
        const int idx = (tx - 8) / ((w - 16) / 3);
        if (sim.screen == tempad::TvaScreen::Guide) {
          if (idx <= 0) sim.stepGuide(-1);
          else if (idx == 1) sim.stepGuide(1);
          else finish();
        } else if (idx <= 0) sim.pruneSelected();
        else if (idx == 1) sim.openTimeDoor();
        else {
          sim.backToReality();
          finish();
          return;
        }
      } else if (sim.screen == tempad::TvaScreen::Monitor && ty >= 94 && ty < 94 + 5 * tempad::kSmallLine) {
        sim.program = (ty - 94) / tempad::kSmallLine;
        if (sim.program < 0) sim.program = 0;
        if (sim.program > 4) sim.program = 4;
        openProgram(sim);
      }
      requestUpdate();
    }
  }
}

void TemPadTvaActivity::render(RenderLock&&) { tempad::drawTvaSim(renderer, sim, alertLit); }

void TemPadGuideActivity::loop() {
  const int n = tempad::kGuideCount;
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    finish();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Right) ||
      mappedInput.wasReleased(MappedInputManager::Button::Down) ||
      mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    page = (page + 1) % n;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Left) ||
      mappedInput.wasReleased(MappedInputManager::Button::Up)) {
    page = (page + n - 1) % n;
    requestUpdate();
    return;
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    if (ty < 48) finish();
    else if (tx < renderer.getScreenWidth() / 2) page = (page + n - 1) % n;
    else page = (page + 1) % n;
    requestUpdate();
  }
}

void TemPadGuideActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("O.B. TVA HANDBOOK", "BUKU PANDUAN PVM O.B."));
  const auto& e = tempad::guideAt(page);
  tempad::drawWrapped(renderer, UI_10_FONT_ID, 12, 58, renderer.getScreenWidth() - 24, 16, 2,
                      tempad::isBm() ? e.titleBm : e.titleEn);
  tempad::drawWrapped(renderer, SMALL_FONT_ID, 12, 96, renderer.getScreenWidth() - 24, 16, 18,
                      tempad::isBm() ? e.bodyBm : e.bodyEn);
  char foot[48];
  snprintf(foot, sizeof(foot), "%d / %d   %s", page + 1, tempad::kGuideCount,
           tempad::t("LEFT/RIGHT PAGE  BACK", "KIRI/KANAN MUKA  KEMBALI"));
  tempad::drawFooter(renderer, foot);
  renderer.displayBuffer();
}

void TemPadStatsActivity::loop() {
  if (mappedInput.wasReleased(MappedInputManager::Button::Back) ||
      mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    finish();
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) finish();
}

void TemPadStatsActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("TEMPAD TELEMETRY", "TELEMETRI TEMPAD"));
  const auto& s = tempad::stats();
  char line[64];
  int y = 58;
  auto row = [&](const char* text) {
    renderer.drawText(UI_10_FONT_ID, 14, y, text, true);
    y += 28;
  };
  snprintf(line, sizeof(line), "%s  %u min", tempad::t("TIME READ", "MASA BACA"), s.secondsRead / 60);
  row(line);
  snprintf(line, sizeof(line), "%s  %u", tempad::t("BOOKS FINISHED", "BUKU TAMAT"), s.booksFinished);
  row(line);
  snprintf(line, sizeof(line), "%s  %u", tempad::t("WORDS READ", "PERKATAAN"), s.wordsRead);
  row(line);
  snprintf(line, sizeof(line), "%s  %u", tempad::t("PAGES READ", "MUKA"), s.pagesRead);
  row(line);
  snprintf(line, sizeof(line), "AVG %u WPM   PEAK %u", s.avgWpm, s.peakWpm);
  row(line);
  snprintf(line, sizeof(line), "%s  %u", tempad::t("STREAK", "RENTETAN"), s.streakDays);
  row(line);

  uint32_t maxW = 1;
  for (int i = 0; i < 7; ++i) maxW = std::max(maxW, s.dayWords[i]);
  const int base = renderer.getScreenHeight() - 58;
  const int bw = (renderer.getScreenWidth() - 40) / 7;
  for (int i = 0; i < 7; ++i) {
    const int bh = static_cast<int>((s.dayWords[i] * 70) / maxW);
    const int x = 20 + i * bw;
    renderer.drawRect(x, base - 70, bw - 6, 70, true);
    if (bh > 0) renderer.fillRect(x, base - bh, bw - 6, bh, true);
  }
  tempad::drawFooter(renderer, tempad::t("BACK", "KEMBALI"));
  renderer.displayBuffer();
}

void TemPadTimerActivity::onEnter() {
  Activity::onEnter();
  remainSec = tempad::state().focusMin * 60;
  requestUpdate();
}

void TemPadTimerActivity::loop() {
  if (running) {
    const long left = static_cast<long>((endMs - millis()) / 1000UL);
    remainSec = left < 0 ? 0 : static_cast<int>(left);
    if (remainSec == 0) {
      running = false;
      onBreak = !onBreak;
      remainSec = (onBreak ? tempad::state().breakMin : tempad::state().focusMin) * 60;
      renderer.invertScreen();
      renderer.displayBuffer();
    } else if ((millis() / 1000UL) % 1UL == 0) {
      requestUpdate();
    }
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    running = !running;
    if (running) endMs = millis() + static_cast<unsigned long>(remainSec) * 1000UL;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    finish();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Up)) {
    tempad::state().focusMin = std::min(90, tempad::state().focusMin + 5);
    if (!running) remainSec = tempad::state().focusMin * 60;
    tempad::saveState();
    requestUpdate();
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down)) {
    tempad::state().focusMin = std::max(5, tempad::state().focusMin - 5);
    if (!running) remainSec = tempad::state().focusMin * 60;
    tempad::saveState();
    requestUpdate();
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    if (ty < 48) finish();
    else {
      running = !running;
      if (running) endMs = millis() + static_cast<unsigned long>(remainSec) * 1000UL;
      requestUpdate();
    }
  }
}

void TemPadTimerActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("FOCUS TIMER", "PEMASA FOKUS"));
  char buf[32];
  snprintf(buf, sizeof(buf), "%02d:%02d", remainSec / 60, remainSec % 60);
  renderer.drawCenteredText(UI_12_FONT_ID, renderer.getScreenHeight() / 2 - 10, buf, true, EpdFontFamily::BOLD);
  renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() / 2 + 28,
                            onBreak ? tempad::t("BREAK", "REHAT") : tempad::t("FOCUS", "FOKUS"));
  tempad::drawFooter(renderer, tempad::t("OK START/PAUSE  U/D MINUTES", "OK MULA/JEDA  AT/BA MINIT"));
  renderer.displayBuffer();
}

TemPadQuotesActivity::TemPadQuotesActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
    : TemPadListActivity("TemPadQuotes", "QUOTE VAULT", "PETI PETIKAN", renderer, mappedInput) {}

void TemPadQuotesActivity::rebuild() {
  rows.clear();
  if (!Storage.exists("/tempad/quotes.txt")) return;
  String raw = Storage.readFile("/tempad/quotes.txt");
  const char* p = raw.c_str();
  while (*p) {
    std::string line;
    while (*p && *p != '\n') line.push_back(*p++);
    if (*p == '\n') p++;
    if (!line.empty()) rows.push_back(line);
  }
}

void TemPadQuotesActivity::activate(int) {}

TemPadSprintActivity::TemPadSprintActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
    : TemPadListActivity("TemPadSprint", "WORD SPRINT", "LARI PECUT", renderer, mappedInput) {}

void TemPadSprintActivity::rebuild() {
  rows.clear();
  char a[48], b[48];
  snprintf(a, sizeof(a), "1 MIN   BEST %d", tempad::state().sprintBest1);
  snprintf(b, sizeof(b), "3 MIN   BEST %d", tempad::state().sprintBest3);
  rows.emplace_back(a);
  rows.emplace_back(b);
}

void TemPadSprintActivity::activate(int index) {
  std::string path = tempad::state().lastBook;
  if (path.empty()) {
    activityManager.pushActivity(std::make_unique<TemPadBookPickerActivity>(renderer, mappedInput));
    return;
  }
  activityManager.replaceActivity(
      std::make_unique<TemPadRsvpActivity>(renderer, mappedInput, path, true, index == 0 ? 60 : 180));
}

void TemPadClockActivity::loop() {
  if (mappedInput.wasReleased(MappedInputManager::Button::Back) ||
      mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    finish();
    return;
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) finish();
  static unsigned long last = 0;
  if (millis() - last > 15000) {
    last = millis();
    requestUpdate();
  }
}

void TemPadClockActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawLogo(renderer, renderer.getScreenWidth() / 2 - 48, 24, 96, 0, true);
  char clock[16] = "--:--";
  time_t now = 0;
  if (halClock.isAvailable() && halClock.utcNow(now) && now > 0) {
    std::tm tm{};
    localtime_r(&now, &tm);
    snprintf(clock, sizeof(clock), "%02d:%02d", tm.tm_hour, tm.tm_min);
  }
  renderer.drawCenteredText(UI_12_FONT_ID, 140, clock, true, EpdFontFamily::BOLD);
  renderer.drawCenteredText(SMALL_FONT_ID, 168, tempad::orgFull());
  char line[48];
  snprintf(line, sizeof(line), "%s %u", tempad::t("STREAK", "RENTETAN"), tempad::stats().streakDays);
  renderer.drawCenteredText(UI_10_FONT_ID, 196, line);
  const char* quote = tempad::t("THE TIMELINE HOLDS.", "GARIS MASA KEKAL.");
  if (Storage.exists("/tempad/quotes.txt")) {
    String raw = Storage.readFile("/tempad/quotes.txt");
    if (raw.length() > 0) quote = raw.c_str();
  }
  renderer.drawCenteredText(SMALL_FONT_ID, 230, quote);
  renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() - 28, tempad::builtBy());
  renderer.displayBuffer();
}

TemPadGameActivity::TemPadGameActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
    : Activity("TemPadGame", renderer, mappedInput) {}

void TemPadGameActivity::reset() {
  static const char* kWords[] = {"PRUNE", "NEXUS", "RESET", "VAULT", "TIMED", "LOOMS", "AGENT", "DOORS"};
  const char* w = kWords[(millis() / 1000) % 8];
  memcpy(target, w, 6);
  memset(board, 0, sizeof(board));
  memset(marks, 0, sizeof(marks));
  memset(guess, 0, sizeof(guess));
  row = 0;
  col = 0;
  done = false;
}

void TemPadGameActivity::onEnter() {
  Activity::onEnter();
  reset();
  requestUpdate();
}

void TemPadGameActivity::submit() {
  if (col < 5) return;
  memcpy(board[row], guess, 5);
  bool used[5] = {};
  for (int i = 0; i < 5; ++i) {
    if (guess[i] == target[i]) {
      marks[row][i] = 2;
      used[i] = true;
    }
  }
  for (int i = 0; i < 5; ++i) {
    if (marks[row][i] == 2) continue;
    marks[row][i] = 0;
    for (int j = 0; j < 5; ++j) {
      if (!used[j] && guess[i] == target[j]) {
        marks[row][i] = 1;
        used[j] = true;
        break;
      }
    }
  }
  if (memcmp(guess, target, 5) == 0) done = true;
  row++;
  col = 0;
  memset(guess, 0, sizeof(guess));
  if (row >= 6) done = true;
}

void TemPadGameActivity::loop() {
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    finish();
    return;
  }
  if (done) {
    if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
      reset();
      requestUpdate();
    }
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Up)) {
    guess[col] = guess[col] ? static_cast<char>('A' + (guess[col] - 'A' + 1) % 26) : 'A';
    requestUpdate();
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down)) {
    guess[col] = guess[col] ? static_cast<char>('A' + (guess[col] - 'A' + 25) % 26) : 'Z';
    requestUpdate();
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Right) && col < 4) {
    col++;
    requestUpdate();
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Left) && col > 0) {
    col--;
    requestUpdate();
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    if (col < 4 && guess[col]) col++;
    else submit();
    requestUpdate();
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    const int w = renderer.getScreenWidth();
    if (ty < 48) finish();
    else if (ty > renderer.getScreenHeight() - 80) {
      submit();
    } else if (tx < w / 3) {
      guess[col] = guess[col] ? static_cast<char>('A' + (guess[col] - 'A' + 25) % 26) : 'Z';
    } else if (tx > 2 * w / 3) {
      guess[col] = guess[col] ? static_cast<char>('A' + (guess[col] - 'A' + 1) % 26) : 'A';
    } else if (col < 4) {
      col++;
    }
    requestUpdate();
  }
}

void TemPadGameActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("TIMELINE SEQUENCE", "JUJUKAN GARIS MASA"));
  const int cell = 28;
  const int ox = (renderer.getScreenWidth() - cell * 5) / 2;
  for (int r = 0; r < 6; ++r) {
    for (int c = 0; c < 5; ++c) {
      const int x = ox + c * cell;
      const int y = 58 + r * cell;
      renderer.drawRect(x, y, cell - 4, cell - 4, true);
      char ch[2] = {0, 0};
      if (r < row) ch[0] = board[r][c];
      else if (r == row && c <= col) ch[0] = guess[c] ? guess[c] : (c == col ? '_' : ' ');
      if (r < row && marks[r][c] == 2) renderer.fillRect(x, y, cell - 4, cell - 4, true);
      renderer.drawText(UI_10_FONT_ID, x + 6, y + 6, ch, r < row && marks[r][c] == 2 ? false : true);
    }
  }
  if (done) {
    renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() - 48, target);
  }
  tempad::drawFooter(renderer, tempad::t("U/D LETTER  L/R SLOT  OK ENTER", "AT/BA HURUF  KI/KA SLOT  OK"));
  renderer.displayBuffer();
}

void TemPadAboutActivity::loop() {
  if (mappedInput.wasReleased(MappedInputManager::Button::Back) ||
      mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    finish();
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) finish();
}

void TemPadAboutActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("ABOUT", "PERIHAL"));
  tempad::drawLogo(renderer, renderer.getScreenWidth() / 2 - 40, 56, 80, 0, true);
  renderer.drawCenteredText(UI_10_FONT_ID, 146, "TVA TEMPAD OS", true, EpdFontFamily::BOLD);
  renderer.drawCenteredText(SMALL_FONT_ID, 168, "CrossPoint Reader 2.1.0");
  renderer.drawCenteredText(SMALL_FONT_ID, 186, "MIT + GPLv3 (wolfSSL)");
  renderer.drawCenteredText(SMALL_FONT_ID, 210, tempad::builtBy());
  renderer.drawCenteredText(SMALL_FONT_ID, 228, "github.com/fhmzhroffcl/rsvptvatempad");
  renderer.drawCenteredText(SMALL_FONT_ID, 252, "X3 / X4 / X4 Classic / X4 Pro");
  tempad::drawFooter(renderer, tempad::t("BACK", "KEMBALI"));
  renderer.displayBuffer();
}

TemPadSettingsActivity::TemPadSettingsActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
    : TemPadListActivity("TemPadSettings", "TEMPAD SETTINGS", "TETAPAN TEMPAD", renderer, mappedInput) {}

void TemPadSettingsActivity::rebuild() {
  rows.clear();
  rows.push_back(std::string(tempad::t("LANGUAGE  ", "BAHASA  ")) + (tempad::isBm() ? "BAHASA MELAYU" : "ENGLISH"));
  char buf[40];
  snprintf(buf, sizeof(buf), "WPM  %d", tempad::state().wpm);
  rows.emplace_back(buf);
  snprintf(buf, sizeof(buf), "%s  %s", tempad::t("CHUNK", "POTONGAN"),
           tempad::state().chunkMode == 2   ? "2W"
           : tempad::state().chunkMode == 3 ? "3W"
           : tempad::state().chunkMode >= 5 ? tempad::t("PHRASE", "FRASA")
                                            : "1W");
  rows.emplace_back(buf);
  rows.push_back(std::string(tempad::t("REDUCED MOTION  ", "GERAKAN DIKURANGKAN  ")) +
                 (tempad::state().reducedMotion ? tempad::t("ON", "HIDUP") : tempad::t("OFF", "MATI")));
  rows.push_back(tempad::t("OPEN CROSSPOINT SETTINGS", "BUKA TETAPAN CROSSPOINT"));
  rows.push_back(tempad::t("ABOUT", "PERIHAL"));
}

void TemPadSettingsActivity::activate(int index) {
  if (index == 0) {
    tempad::toggleLang();
    tempad::state().language = tempad::lang();
    tempad::saveState();
    tempad::applyLanguage();
  } else if (index == 1) {
    tempad::state().wpm = tempad::state().wpm >= 900 ? 150 : tempad::state().wpm + 20;
    tempad::saveState();
  } else if (index == 2) {
    int c = tempad::state().chunkMode;
    tempad::state().chunkMode = c == 1 ? 2 : c == 2 ? 3 : c == 3 ? 5 : 1;
    tempad::saveState();
  } else if (index == 3) {
    tempad::state().reducedMotion = !tempad::state().reducedMotion;
    tempad::saveState();
  } else if (index == 4) {
    activityManager.goToSettings();
    return;
  } else {
    activityManager.pushActivity(std::make_unique<TemPadAboutActivity>(renderer, mappedInput));
    return;
  }
  rebuild();
  requestUpdate();
}
