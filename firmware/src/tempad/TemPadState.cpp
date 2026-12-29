#include "TemPadState.h"

#include <HalStorage.h>
#include <I18n.h>

#include <cstdio>
#include <cstdlib>
#include <cstring>

#include "rsvp/Timing.h"

namespace tempad {
namespace {
State gState;
constexpr const char* kPath = "/tempad/state.txt";

int parseInt(const char* s, int fallback) {
  if (!s || !*s) return fallback;
  return std::atoi(s);
}
}  // namespace

State& state() { return gState; }

void applyLanguage() {
  setLang(gState.language);
  // CrossPoint ships Indonesian, the closest built-in neighbour to Bahasa Melayu.
  I18N.setLanguage(isBm() ? Language::ID : Language::EN);
}

void loadState() {
  Storage.ensureDirectoryExists("/tempad");
  if (!Storage.exists(kPath)) {
    applyLanguage();
    return;
  }
  String raw = Storage.readFile(kPath);
  const char* p = raw.c_str();
  char line[192];
  while (*p) {
    size_t n = 0;
    while (*p && *p != '\n' && n + 1 < sizeof(line)) line[n++] = *p++;
    line[n] = 0;
    if (*p == '\n') p++;
    char* eq = std::strchr(line, '=');
    if (!eq) continue;
    *eq = 0;
    const char* key = line;
    const char* val = eq + 1;
    if (std::strcmp(key, "lang") == 0) gState.language = (std::strcmp(val, "bm") == 0) ? Lang::Bm : Lang::En;
    else if (std::strcmp(key, "wpm") == 0) gState.wpm = rsvp::clampWpm(parseInt(val, gState.wpm));
    else if (std::strcmp(key, "chunk") == 0) gState.chunkMode = parseInt(val, 1);
    else if (std::strcmp(key, "pause") == 0) gState.pauseWeight = parseInt(val, 2);
    else if (std::strcmp(key, "warmup") == 0) gState.warmup = parseInt(val, 1) != 0;
    else if (std::strcmp(key, "book") == 0) gState.lastBook = val;
    else if (std::strcmp(key, "word") == 0) gState.lastWord = parseInt(val, 0);
    else if (std::strcmp(key, "best1") == 0) gState.sprintBest1 = parseInt(val, 0);
    else if (std::strcmp(key, "best3") == 0) gState.sprintBest3 = parseInt(val, 0);
    else if (std::strcmp(key, "focus") == 0) gState.focusMin = parseInt(val, 25);
    else if (std::strcmp(key, "break") == 0) gState.breakMin = parseInt(val, 5);
    else if (std::strcmp(key, "motion") == 0) gState.reducedMotion = parseInt(val, 0) != 0;
  }
  applyLanguage();
}

void saveState() {
  Storage.ensureDirectoryExists("/tempad");
  char buf[512];
  std::snprintf(buf, sizeof(buf),
                "lang=%s\nwpm=%d\nchunk=%d\npause=%d\nwarmup=%d\nbook=%s\nword=%d\nbest1=%d\nbest3=%d\nfocus=%d\nbreak=%d\nmotion=%d\n",
                gState.language == Lang::Bm ? "bm" : "en", gState.wpm, gState.chunkMode, gState.pauseWeight,
                gState.warmup ? 1 : 0, gState.lastBook.c_str(), gState.lastWord, gState.sprintBest1, gState.sprintBest3,
                gState.focusMin, gState.breakMin, gState.reducedMotion ? 1 : 0);
  Storage.writeFile(kPath, String(buf));
}

}  // namespace tempad
