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
#include "tempad/TemPadChrome.h"
#include "tempad/TemPadL10n.h"
#include "tempad/TemPadState.h"
#include "tempad/TemPadStats.h"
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
  }
}

void TemPadListActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t(titleEn, titleBm));
  const int h = tempad::rowHeight(mappedInput);
  const int n = static_cast<int>(rows.size());
  int start = 0;
  const int vis = std::max(1, (renderer.getScreenHeight() - 84) / h);
  if (selected >= vis) start = selected - vis + 1;
  for (int i = start; i < n; ++i) {
    const int y = 54 + (i - start) * h;
    if (y + h > renderer.getScreenHeight() - 28) break;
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

void TemPadTvaActivity::loop() {
  const int n = static_cast<int>(tempad::branches().size());
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    finish();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Up)) {
    sim.select((sim.selected + n - 1) % n);
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down)) {
    sim.select((sim.selected + 1) % n);
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    sim.pruneSelected();
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Right) ||
      mappedInput.wasReleased(MappedInputManager::Button::Left)) {
    sim.timeDoor();
    requestUpdate();
    return;
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    const int h = renderer.getScreenHeight();
    if (ty < 48) finish();
    else if (ty > h - 80) sim.timeDoor();
    else if (tx > renderer.getScreenWidth() / 2) sim.pruneSelected();
    else sim.select((sim.selected + 1) % n);
    requestUpdate();
  }
}

void TemPadTvaActivity::render(RenderLock&&) {
  renderer.clearScreen();
  tempad::drawHeader(renderer, tempad::t("TIMELINE BRANCH MONITOR", "MONITOR CABANG GARIS MASA"));
  const auto& b = sim.current();
  const int x = 14;
  int y = 58;
  auto line = [&](const char* k, const char* v) {
    renderer.drawText(SMALL_FONT_ID, x, y, k, true);
    renderer.drawText(UI_10_FONT_ID, x, y + 14, v, true, EpdFontFamily::BOLD);
    y += 36;
  };
  line(tempad::t("UNIVERSE ID", "ID ALAM"), b.universe);
  line(tempad::t("NEXUS EVENT", "PERISTIWA NEXUS"), tempad::isBm() ? b.nexusBm : b.nexusEn);
  char ve[16];
  snprintf(ve, sizeof(ve), "%d VE", b.variance);
  line(tempad::t("VARIANCE ENERGY", "TENAGA VARIASI"), ve);
  line(tempad::t("COORDINATES", "KOORDINAT"), b.coords);
  const char* status = sim.isPruned(sim.selected) ? tempad::t("PRUNED", "DIPANGKAS")
                       : b.sacred                 ? tempad::t("SACRED TIMELINE HOLDS", "GARIS MASA SUCI KEKAL")
                                                  : tempad::t("ACTIVE", "AKTIF");
  line(tempad::t("STATUS", "STATUS"), status);
  if (!sim.lastEvent.empty()) renderer.drawText(SMALL_FONT_ID, x, y, sim.lastEvent.c_str(), true);
  char foot[64];
  snprintf(foot, sizeof(foot), "%s  %d/%d", tempad::isBm() ? b.nameBm : b.nameEn, sim.selected + 1,
           static_cast<int>(tempad::branches().size()));
  renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() - 44, foot);
  tempad::drawFooter(renderer, mappedInput.hasTouch()
                                   ? tempad::t("TAP SELECT  RIGHT PRUNE  BOTTOM DOOR",
                                               "KETIK PILIH  KANAN PANGKAS  BAWAH PINTU")
                                   : tempad::t("U/D SELECT  OK PRUNE  L/R TIME DOOR",
                                               "AT/BA PILIH  OK PANGKAS  KI/KA PINTU"));
  renderer.displayBuffer();
}

void TemPadGuideActivity::loop() {
  const int n = static_cast<int>(tempad::guidebook().size());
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
  const auto& e = tempad::guidebook()[static_cast<size_t>(page)];
  renderer.drawText(UI_10_FONT_ID, 12, 58, tempad::isBm() ? e.titleBm : e.titleEn, true, EpdFontFamily::BOLD);
  const char* body = tempad::isBm() ? e.bodyBm : e.bodyEn;
  // Simple wrap at ~42 chars.
  int y = 84;
  const char* p = body;
  while (*p && y < renderer.getScreenHeight() - 40) {
    char line[48];
    int n = 0;
    int lastSpace = -1;
    while (p[n] && n < 42) {
      if (p[n] == ' ') lastSpace = n;
      n++;
    }
    if (p[n] && lastSpace > 0) n = lastSpace;
    memcpy(line, p, static_cast<size_t>(n));
    line[n] = 0;
    renderer.drawText(SMALL_FONT_ID, 12, y, line, true);
    y += 16;
    p += n;
    while (*p == ' ') p++;
  }
  tempad::drawFooter(renderer, tempad::t("LEFT/RIGHT PAGE  BACK", "KIRI/KANAN MUKA  KEMBALI"));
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
    y += 22;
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
  const int base = renderer.getScreenHeight() - 48;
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
  renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() / 2 + 20,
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
    activityManager.goToSettings();
    return;
  } else {
    activityManager.pushActivity(std::make_unique<TemPadAboutActivity>(renderer, mappedInput));
    return;
  }
  rebuild();
  requestUpdate();
}
