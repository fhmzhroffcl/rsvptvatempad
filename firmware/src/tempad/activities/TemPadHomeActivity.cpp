#include "TemPadHomeActivity.h"

#include <GfxRenderer.h>

#include <cstdio>

#include "MappedInputManager.h"
#include "activities/ActivityManager.h"
#include "activities/home/HomeActivity.h"
#include "activities/settings/KOReaderSettingsActivity.h"
#include "tempad/TemPadChrome.h"
#include "tempad/TemPadL10n.h"
#include "tempad/TemPadState.h"
#include "tempad/activities/TemPadApps.h"
#include "tempad/activities/TemPadRsvpActivity.h"

void TemPadHomeActivity::onEnter() {
  Activity::onEnter();
  tempad::applyLanguage();
  requestUpdate();
}

const char* TemPadHomeActivity::label(int index) const {
  using tempad::t;
  switch (index) {
    case 0: return t("RSVP SPEED READER", "PEMBACA LAJU RSVP");
    case 1: return t("RESUME LAST BOOK", "SAMBUNG BUKU TERAKHIR");
    case 2: return t("ARCHIVE / LIBRARY", "ARKIB / PERPUSTAKAAN");
    case 3: return t("FILE BROWSER", "PELAYAR FAIL");
    case 4: return t("TVA TEMPAD SIM", "SIM TEMPAD PVM");
    case 5: return t("O.B. GUIDEBOOK", "BUKU PANDUAN O.B.");
    case 6: return t("KOREADER PROGRESS SYNC", "SEGARAK KEMAJUAN KOREADER");
    case 7: return t("TEMPAD TELEMETRY", "TELEMETRI TEMPAD");
    case 8: return t("FOCUS TIMER", "PEMASA FOKUS");
    case 9: return t("QUOTE VAULT", "PETI PETIKAN");
    case 10: return t("WORD SPRINT", "LARI PECUT PERKATAAN");
    case 11: return t("DESK CLOCK / STANDBY", "JAM MEJA / SEDIA");
    case 12: return t("TIMELINE PUZZLE", "TEKA-TEKI GARIS MASA");
    case 13: return t("FILE TRANSFER", "PINDAH FAIL");
    case 14: return t("SETTINGS", "TETAPAN");
    default: return t("ABOUT", "PERIHAL");
  }
}

int TemPadHomeActivity::visibleTop() const {
  const int h = tempad::rowHeight(mappedInput);
  const int top = 54;
  const int avail = renderer.getScreenHeight() - top - 52;
  const int vis = avail / h;
  int start = selected - vis / 2;
  if (start < 0) start = 0;
  if (start + vis > kCount) start = kCount - vis;
  if (start < 0) start = 0;
  return start;
}

void TemPadHomeActivity::activate(int index) {
  selected = index;
  switch (index) {
    case 0:
      activityManager.pushActivity(std::make_unique<TemPadBookPickerActivity>(renderer, mappedInput));
      break;
    case 1: {
      const auto& path = tempad::state().lastBook;
      if (path.empty()) {
        activityManager.pushActivity(std::make_unique<TemPadBookPickerActivity>(renderer, mappedInput));
      } else {
        activityManager.replaceActivity(std::make_unique<TemPadRsvpActivity>(renderer, mappedInput, path));
      }
      break;
    }
    case 2:
      activityManager.goToLibrary();
      break;
    case 3:
      activityManager.goToFileBrowser();
      break;
    case 4:
      activityManager.pushActivity(std::make_unique<TemPadTvaActivity>(renderer, mappedInput));
      break;
    case 5:
      activityManager.pushActivity(std::make_unique<TemPadGuideActivity>(renderer, mappedInput));
      break;
    case 6:
      activityManager.pushActivity(std::make_unique<KOReaderSettingsActivity>(renderer, mappedInput));
      break;
    case 7:
      activityManager.pushActivity(std::make_unique<TemPadStatsActivity>(renderer, mappedInput));
      break;
    case 8:
      activityManager.pushActivity(std::make_unique<TemPadTimerActivity>(renderer, mappedInput));
      break;
    case 9:
      activityManager.pushActivity(std::make_unique<TemPadQuotesActivity>(renderer, mappedInput));
      break;
    case 10:
      activityManager.pushActivity(std::make_unique<TemPadSprintActivity>(renderer, mappedInput));
      break;
    case 11:
      activityManager.pushActivity(std::make_unique<TemPadClockActivity>(renderer, mappedInput));
      break;
    case 12:
      activityManager.pushActivity(std::make_unique<TemPadGameActivity>(renderer, mappedInput));
      break;
    case 13:
      activityManager.goToFileTransfer();
      break;
    case 14:
      activityManager.pushActivity(std::make_unique<TemPadSettingsActivity>(renderer, mappedInput));
      break;
    default:
      activityManager.pushActivity(std::make_unique<TemPadAboutActivity>(renderer, mappedInput));
      break;
  }
}

void TemPadHomeActivity::loop() {
  if (mappedInput.wasReleased(MappedInputManager::Button::Up) ||
      mappedInput.wasReleased(MappedInputManager::Button::Left)) {
    selected = (selected + kCount - 1) % kCount;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Down) ||
      mappedInput.wasReleased(MappedInputManager::Button::Right)) {
    selected = (selected + 1) % kCount;
    requestUpdate();
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Confirm)) {
    activate(selected);
    return;
  }
  if (mappedInput.wasReleased(MappedInputManager::Button::Back)) {
    tempad::toggleLang();
    tempad::state().language = tempad::lang();
    tempad::saveState();
    tempad::applyLanguage();
    requestUpdate();
    return;
  }
  int tx = 0, ty = 0;
  if (mappedInput.hasTouch() && mappedInput.wasScreenTapped(tx, ty)) {
    const int h = tempad::rowHeight(mappedInput);
    const int start = visibleTop();
    int row = 0;
    if (tempad::hitRow(tx, ty, 54, h, kCount - start, row)) {
      activate(start + row);
    }
  }
}

void TemPadHomeActivity::render(RenderLock&&) {
  renderer.clearScreen();
  char right[24];
  snprintf(right, sizeof(right), "%s  EN/BM", tempad::org());
  tempad::drawHeader(renderer, tempad::t("TEMPAD OS", "OS TEMPAD"), right);
  const int h = tempad::rowHeight(mappedInput);
  const int start = visibleTop();
  const int top = 54;
  const int maxY = renderer.getScreenHeight() - 52;
  for (int i = start; i < kCount; ++i) {
    const int y = top + (i - start) * h;
    if (y + h > maxY) break;
    tempad::drawInvertedRow(renderer, y, h, label(i), i == selected);
  }
  tempad::drawFooter(renderer, mappedInput.hasTouch()
                                   ? tempad::t("TAP ROW  ·  BACK TOGGLES EN/BM", "KETIK BARIS  ·  KEMBALI TUKAR EN/BM")
                                   : tempad::t("UP/DOWN  CONFIRM  BACK=EN/BM", "ATAS/BAWAH  SAH  KEMBALI=EN/BM"));
  renderer.displayBuffer();
}
