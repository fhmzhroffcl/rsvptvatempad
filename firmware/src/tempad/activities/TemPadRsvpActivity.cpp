#include "TemPadRsvpActivity.h"

#include <Arduino.h>
#include <GfxRenderer.h>
#include <HalStorage.h>

#include <algorithm>
#include <cstdio>
#include <string>

#include "MappedInputManager.h"
#include "fontIds.h"
#include "tempad/TemPadChrome.h"
#include "tempad/TemPadCjkFont.h"
#include "tempad/TemPadCjkText.h"
#include "tempad/TemPadL10n.h"
#include "tempad/TemPadState.h"
#include "tempad/TemPadStats.h"
#include "tempad/rsvp/Chunker.h"
#include "tempad/rsvp/Timeline.h"
#include "tempad/rsvp/Timing.h"

TemPadRsvpActivity::TemPadRsvpActivity(GfxRenderer& renderer, MappedInputManager& mappedInput, std::string path,
                                       bool sprintMode, int sprintSecs)
    : Activity("TemPadRsvp", renderer, mappedInput),
      bookPath(std::move(path)),
      sprint(sprintMode),
      sprintSeconds(sprintSecs) {}

void TemPadRsvpActivity::onEnter() {
  Activity::onEnter();
  sessionStartMs = millis();
  wordsThisSession = 0;
  playWords = 0;
  playing = false;
  if (!book.open(bookPath)) {
    status = tempad::t("UNABLE TO READ FILE", "FAIL TIDAK DAPAT DIBACA");
    requestUpdate();
    return;
  }
  wordIndex = 0;
  if (tempad::state().lastBook == bookPath) wordIndex = tempad::state().lastWord;
  if (wordIndex >= book.wordCount()) wordIndex = 0;
  ensureWindow();
  if (sprint) {
    sprintEndMs = millis() + static_cast<unsigned long>(sprintSeconds) * 1000UL;
    playing = true;
    nextTickMs = millis();
  }
  requestUpdate();
}

void TemPadRsvpActivity::onExit() {
  persist();
  const uint32_t secs = (millis() - sessionStartMs) / 1000UL;
  tempad::noteReading(secs, static_cast<uint32_t>(wordsThisSession),
                      static_cast<uint32_t>(tempad::rsvp::currentPageForWord(wordIndex, book.wordCount())),
                      tempad::state().wpm, wordIndex + 1 >= book.wordCount());
  book.close();
  Activity::onExit();
}

void TemPadRsvpActivity::persist() {
  if (book.isOpen()) book.saveReaderProgress(wordIndex);
}

int TemPadRsvpActivity::localIndex() const {
  for (size_t i = 0; i < window.size(); ++i) {
    if (window[i].wordIndex == wordIndex) return static_cast<int>(i);
  }
  return 0;
}

bool TemPadRsvpActivity::ensureWindow() {
  if (!book.isOpen()) return false;
  if (!window.empty()) {
    const int first = window.front().wordIndex;
    const int last = window.back().wordIndex;
    if (wordIndex >= first + 4 && wordIndex <= last - 4) return true;
  }
  return book.loadWindow(wordIndex, 48, window, windowStart);
}

void TemPadRsvpActivity::togglePlay() {
  playing = !playing;
  if (playing) nextTickMs = millis();
  requestUpdate();
}

void TemPadRsvpActivity::stepWpm(int delta) {
  tempad::state().wpm = tempad::rsvp::clampWpm(tempad::state().wpm + delta);
  tempad::saveState();
  requestUpdate();
}

void TemPadRsvpActivity::jumpWord(int dir) {
  wordIndex = std::max(0, std::min(book.wordCount() - 1, wordIndex + dir));
  ensureWindow();
  persist();
  requestUpdate();
}

void TemPadRsvpActivity::jumpSentence(int dir) {
  if (!ensureWindow()) return;
  int i = localIndex();
  if (dir < 0) {
    while (i > 0 && !window[static_cast<size_t>(i - 1)].sentenceEnd) i--;
    if (i > 0) i--;
    while (i > 0 && !window[static_cast<size_t>(i - 1)].sentenceEnd) i--;
  } else {
    while (i < static_cast<int>(window.size()) - 1 && !window[static_cast<size_t>(i)].sentenceEnd) i++;
    if (i < static_cast<int>(window.size()) - 1) i++;
  }
  wordIndex = window[static_cast<size_t>(i)].wordIndex;
  ensureWindow();
  persist();
  requestUpdate();
}

void TemPadRsvpActivity::jumpParagraph(int dir) {
  if (!ensureWindow()) return;
  int i = localIndex();
  if (dir < 0) {
    while (i > 0 && !window[static_cast<size_t>(i - 1)].paragraphEnd) i--;
    if (i > 0) i--;
    while (i > 0 && !window[static_cast<size_t>(i - 1)].paragraphEnd) i--;
  } else {
    while (i < static_cast<int>(window.size()) - 1 && !window[static_cast<size_t>(i)].paragraphEnd) i++;
    if (i < static_cast<int>(window.size()) - 1) i++;
  }
  wordIndex = window[static_cast<size_t>(i)].wordIndex;
  ensureWindow();
  persist();
  requestUpdate();
}

void TemPadRsvpActivity::saveQuote() {
  if (!ensureWindow() || window.empty()) return;
  Storage.ensureDirectoryExists("/tempad");
  String existing;
  if (Storage.exists("/tempad/quotes.txt")) existing = Storage.readFile("/tempad/quotes.txt");
  const auto chunk = tempad::rsvp::chunkAt(window, localIndex(), tempad::state().chunkMode);
  existing += String(book.title().c_str()) + " | " + chunk.display.c_str() + "\n";
  Storage.writeFile("/tempad/quotes.txt", existing);
  status = tempad::t("QUOTE SAVED", "PETIKAN DISIMPAN");
  requestUpdate();
}

void TemPadRsvpActivity::loop() {
  if (sprint && playing && millis() >= sprintEndMs) {
    playing = false;
    const int wpm = wordsThisSession;  // words in the sprint window ~= WPM for 60s; scale for 180s
    const int scored = sprintSeconds > 0 ? (wordsThisSession * 60) / sprintSeconds : wordsThisSession;
    if (sprintSeconds <= 60) {
      if (scored > tempad::state().sprintBest1) tempad::state().sprintBest1 = scored;
    } else if (scored > tempad::state().sprintBest3) {
      tempad::state().sprintBest3 = scored;
    }
    tempad::saveState();
    char buf[48];
    snprintf(buf, sizeof(buf), "%s %d WPM", tempad::t("SPRINT", "PECUT"), scored);
    status = buf;
    (void)wpm;
    requestUpdate();
    return;
  }

  if (playing && millis() >= nextTickMs && ensureWindow()) {
    const auto chunk = tempad::rsvp::chunkAt(window, localIndex(), tempad::state().chunkMode);
    const int wpm = tempad::rsvp::warmupWpm(tempad::state().wpm, playWords, tempad::state().warmup);
    nextTickMs = millis() + static_cast<unsigned long>(
                                tempad::rsvp::delayMs(chunk.display, wpm, chunk.paragraphEnd, chunk.wordCount(),
                                                      tempad::state().pauseWeight));
    const int next = chunk.endWordIndex + 1;
    wordsThisSession += chunk.wordCount();
    playWords += chunk.wordCount();
    if (next >= book.wordCount()) {
      wordIndex = book.wordCount() - 1;
      playing = false;
    } else {
      wordIndex = next;
    }
    ensureWindow();
    requestUpdate();
    return;
  }

  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    togglePlay();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    persist();
    finish();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Left)) {
    jumpWord(-1);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Right)) {
    jumpWord(1);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Up)) {
    stepWpm(tempad::rsvp::WPM_STEP);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down)) {
    stepWpm(-tempad::rsvp::WPM_STEP);
    return;
  }
  if (mappedInput.wasLongPressed(MappedInputManager::Button::Left, 600)) {
    jumpSentence(-1);
    return;
  }
  if (mappedInput.wasLongPressed(MappedInputManager::Button::Right, 600)) {
    jumpSentence(1);
    return;
  }
  if (mappedInput.wasLongPressed(MappedInputManager::Button::Confirm, 700)) {
    saveQuote();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::PageBack)) {
    jumpParagraph(-1);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::PageForward)) {
    jumpParagraph(1);
    return;
  }

  int tx = 0, ty = 0;
  if (mappedInput.hasTouch()) {
    const int w = renderer.getScreenWidth();
    const int h = renderer.getScreenHeight();
    if (mappedInput.isScreenTouchHeld(tx, ty) && ty > h - 70) {
      scrubbing = true;
      playing = false;
      const float ratio = std::max(0.f, std::min(1.f, static_cast<float>(tx) / static_cast<float>(w)));
      wordIndex = static_cast<int>(ratio * static_cast<float>(std::max(0, book.wordCount() - 1)));
      ensureWindow();
      requestUpdate();
      return;
    }
    if (scrubbing && mappedInput.wasScreenTouchReleased()) {
      scrubbing = false;
      persist();
      requestUpdate();
      return;
    }
    if (mappedInput.wasScreenTapped(tx, ty)) {
      if (ty < 48) {
        persist();
        finish();
        return;
      }
      if (ty > h - 70) return;
      if (tx < w / 3) {
        stepWpm(-tempad::rsvp::WPM_STEP);
      } else if (tx > (w * 2) / 3) {
        stepWpm(tempad::rsvp::WPM_STEP);
      } else {
        togglePlay();
      }
    }
  }
}

void TemPadRsvpActivity::drawOrp(const tempad::rsvp::Chunk& chunk) {
  const int w = renderer.getScreenWidth();
  const int h = renderer.getScreenHeight();
  const int cy = h / 2 - 8;
  if (chunk.display.empty()) {
    renderer.drawCenteredText(UI_12_FONT_ID, cy, tempad::t("NO TEXT", "TIADA TEKS"));
    return;
  }
  if (tempad::cjk::containsCjk(chunk.display.c_str())) {
    // Bionic/ORP splitting would cut a UTF-8 character. Show the short group intact.
    tempad::ensureUiCjkFallback(renderer, UI_12_FONT_ID, chunk.display.c_str());
    renderer.drawCenteredText(UI_12_FONT_ID, cy, chunk.display.c_str(), true, EpdFontFamily::BOLD);
    return;
  }
  const int fonts[3] = {UI_12_FONT_ID, UI_10_FONT_ID, SMALL_FONT_ID};
  int font = SMALL_FONT_ID;
  const int margin = 12;
  const int anchor = w * 42 / 100;
  const int focal = chunk.focalIndex;
  std::string left = chunk.display.substr(0, static_cast<size_t>(std::max(0, focal)));
  std::string mid = focal < static_cast<int>(chunk.display.size()) ? chunk.display.substr(static_cast<size_t>(focal), 1) : "";
  std::string right = focal + 1 < static_cast<int>(chunk.display.size()) ? chunk.display.substr(static_cast<size_t>(focal + 1)) : "";
  for (int f : fonts) {
    const int lw = renderer.getTextWidth(f, left.c_str());
    const int mw = renderer.getTextWidth(f, mid.c_str(), EpdFontFamily::BOLD);
    const int rw = renderer.getTextWidth(f, right.c_str());
    const int x = anchor - lw - mw / 2;
    if (x >= margin && x + lw + mw + rw <= w - margin) {
      font = f;
      break;
    }
  }
  const int lw = renderer.getTextWidth(font, left.c_str());
  const int mw = renderer.getTextWidth(font, mid.c_str(), EpdFontFamily::BOLD);
  int x = anchor - lw - mw / 2;
  if (x < margin) x = margin;
  renderer.drawText(font, x, cy, left.c_str(), true);
  renderer.drawText(font, x + lw, cy, mid.c_str(), true, EpdFontFamily::BOLD);
  renderer.drawText(font, x + lw + mw, cy, right.c_str(), true);
  const int tickX = x + lw + mw / 2;
  renderer.drawLine(tickX, cy - 10, tickX, cy - 2, true);
  renderer.drawLine(tickX, cy + 18, tickX, cy + 26, true);
  // Phrase and bionic chunks that still overflow wrap onto a second line under the ticks.
  if (chunk.display.find(' ') != std::string::npos &&
      renderer.getTextWidth(font, chunk.display.c_str()) > w - margin * 2) {
    renderer.drawCenteredText(SMALL_FONT_ID, cy + 40, chunk.display.c_str());
  }
}

void TemPadRsvpActivity::drawTimeline() {
  const int w = renderer.getScreenWidth();
  const int y = renderer.getScreenHeight() - 78;
  const int pages = tempad::rsvp::estimatedPages(book.wordCount());
  const int page = tempad::rsvp::currentPageForWord(wordIndex, book.wordCount(), pages);
  const float progress = tempad::rsvp::pageProgress(page, pages);
  const int x0 = 12;
  const int x1 = w - 12;
  renderer.drawLine(x0, y, x1, y, 2, true);
  int strands[tempad::rsvp::MAX_VISIBLE_STRANDS];
  const int n = tempad::rsvp::visibleUnreadPages(page, pages, strands, 36);
  for (int i = 0; i < n; ++i) {
    const float p = tempad::rsvp::pageProgress(strands[i], pages);
    const int sx = x0 + static_cast<int>(p * (x1 - x0));
    renderer.drawLine(sx, y, sx + 6, y - 8 - (i % 5), true);
  }
  const int cx = x0 + static_cast<int>(progress * (x1 - x0));
  renderer.fillRect(cx - 2, y - 6, 4, 12, true);
  char label[48];
  snprintf(label, sizeof(label), "%s %d / %d  %d%%", tempad::t("PAGE", "MUKA"), page, pages,
           tempad::rsvp::percentForWord(wordIndex, book.wordCount()));
  renderer.drawText(SMALL_FONT_ID, 12, y + 10, label, true);
}

void TemPadRsvpActivity::render(RenderLock&&) {
  renderer.clearScreen();
  char right[32];
  snprintf(right, sizeof(right), "%d WPM", tempad::state().wpm);
  tempad::preferCjkFallback(renderer, book.title().c_str());
  tempad::drawHeader(renderer, book.title().c_str(), right);
  if (tempad::cjk::containsCjk(book.title().c_str()) && !tempad::cjkPackReady()) {
    renderer.drawCenteredText(SMALL_FONT_ID, 52, tempad::cjkMissingMessage());
  }
  if (!status.empty()) renderer.drawCenteredText(SMALL_FONT_ID, 52, status.c_str());
  if (ensureWindow() && !window.empty()) {
    drawOrp(tempad::rsvp::chunkAt(window, localIndex(), tempad::state().chunkMode));
  } else {
    renderer.drawCenteredText(UI_10_FONT_ID, renderer.getScreenHeight() / 2, status.c_str());
  }
  renderer.drawCenteredText(SMALL_FONT_ID, renderer.getScreenHeight() / 2 + 36,
                            playing ? tempad::t("PLAYING", "BERMAIN") : tempad::t("HOLD", "TAHAN"));
  drawTimeline();
  tempad::drawFooter(renderer, mappedInput.hasTouch()
                                   ? tempad::t("TAP CENTER PLAY  L/R WPM  DRAG TIMELINE",
                                               "KETIK TENGAH MAIN  KIRI/KANAN WPM  LERET GARIS")
                                   : tempad::t("OK PLAY  L/R WORD  U/D WPM  HOLD=QUOTE",
                                               "OK MAIN  KI/KA KATA  AT/BA WPM  TAHAN=PETIK"));
  renderer.displayBuffer();
}
