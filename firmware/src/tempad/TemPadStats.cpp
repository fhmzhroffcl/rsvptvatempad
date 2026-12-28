#include "TemPadStats.h"

#include <HalClock.h>
#include <HalStorage.h>

#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <ctime>

namespace tempad {
namespace {
Stats gStats;
constexpr const char* kPath = "/tempad/stats.txt";

int parseInt(const char* s) { return s ? std::atoi(s) : 0; }

void rollDay(uint32_t today) {
  if (today == 0) return;
  if (gStats.lastDay == 0) {
    gStats.lastDay = today;
    gStats.streakDays = 1;
  } else if (today != gStats.lastDay) {
    // Consecutive calendar days keep the streak; any gap resets to 1.
    const uint32_t y = gStats.lastDay / 10000;
    const uint32_t m = (gStats.lastDay / 100) % 100;
    const uint32_t d = gStats.lastDay % 100;
    std::tm tm{};
    tm.tm_year = static_cast<int>(y) - 1900;
    tm.tm_mon = static_cast<int>(m) - 1;
    tm.tm_mday = static_cast<int>(d) + 1;
    std::mktime(&tm);
    const uint32_t next = static_cast<uint32_t>((tm.tm_year + 1900) * 10000 + (tm.tm_mon + 1) * 100 + tm.tm_mday);
    gStats.streakDays = (today == next) ? gStats.streakDays + 1 : 1;
    gStats.lastDay = today;
  }
  // Shift the 7-day window so index 6 is today.
  int slot = -1;
  for (int i = 0; i < 7; ++i) {
    if (gStats.dayStamp[i] == today) slot = i;
  }
  if (slot < 0) {
    for (int i = 0; i < 6; ++i) {
      gStats.dayStamp[i] = gStats.dayStamp[i + 1];
      gStats.dayWords[i] = gStats.dayWords[i + 1];
    }
    gStats.dayStamp[6] = today;
    gStats.dayWords[6] = 0;
  }
}
}  // namespace

Stats& stats() { return gStats; }

uint32_t todayStamp() {
  time_t now = 0;
  if (halClock.isAvailable() && halClock.utcNow(now) && now > 0) {
    std::tm tm{};
    localtime_r(&now, &tm);
    return static_cast<uint32_t>((tm.tm_year + 1900) * 10000 + (tm.tm_mon + 1) * 100 + tm.tm_mday);
  }
  // No RTC: keep a monotonic day counter starting at 1 so streaks still persist.
  return gStats.lastDay == 0 ? 1 : gStats.lastDay;
}

void loadStats() {
  Storage.ensureDirectoryExists("/tempad");
  if (!Storage.exists(kPath)) return;
  String raw = Storage.readFile(kPath);
  const char* p = raw.c_str();
  char line[96];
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
    if (std::strcmp(key, "seconds") == 0) gStats.secondsRead = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "books") == 0) gStats.booksFinished = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "pages") == 0) gStats.pagesRead = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "words") == 0) gStats.wordsRead = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "avg") == 0) gStats.avgWpm = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "peak") == 0) gStats.peakWpm = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "streak") == 0) gStats.streakDays = static_cast<uint32_t>(parseInt(val));
    else if (std::strcmp(key, "day") == 0) gStats.lastDay = static_cast<uint32_t>(parseInt(val));
    else if (std::strncmp(key, "d", 1) == 0 && key[1] >= '0' && key[1] <= '6' && key[2] == 0) {
      gStats.dayStamp[key[1] - '0'] = static_cast<uint32_t>(parseInt(val));
    } else if (std::strncmp(key, "w", 1) == 0 && key[1] >= '0' && key[1] <= '6' && key[2] == 0) {
      gStats.dayWords[key[1] - '0'] = static_cast<uint32_t>(parseInt(val));
    }
  }
}

void saveStats() {
  Storage.ensureDirectoryExists("/tempad");
  char buf[512];
  int n = std::snprintf(buf, sizeof(buf),
                        "seconds=%u\nbooks=%u\npages=%u\nwords=%u\navg=%u\npeak=%u\nstreak=%u\nday=%u\n",
                        gStats.secondsRead, gStats.booksFinished, gStats.pagesRead, gStats.wordsRead, gStats.avgWpm,
                        gStats.peakWpm, gStats.streakDays, gStats.lastDay);
  for (int i = 0; i < 7 && n > 0 && n < static_cast<int>(sizeof(buf)); ++i) {
    n += std::snprintf(buf + n, sizeof(buf) - static_cast<size_t>(n), "d%d=%u\nw%d=%u\n", i, gStats.dayStamp[i], i,
                       gStats.dayWords[i]);
  }
  Storage.writeFile(kPath, String(buf));
}

void noteReading(uint32_t seconds, uint32_t words, uint32_t pages, int wpm, bool finishedBook) {
  const uint32_t today = todayStamp();
  rollDay(today);
  gStats.secondsRead += seconds;
  gStats.wordsRead += words;
  gStats.pagesRead += pages;
  if (finishedBook) gStats.booksFinished += 1;
  if (wpm > 0) {
    if (static_cast<uint32_t>(wpm) > gStats.peakWpm) gStats.peakWpm = static_cast<uint32_t>(wpm);
    if (gStats.avgWpm == 0) gStats.avgWpm = static_cast<uint32_t>(wpm);
    else gStats.avgWpm = (gStats.avgWpm * 3 + static_cast<uint32_t>(wpm)) / 4;
  }
  int slot = 6;
  for (int i = 0; i < 7; ++i) {
    if (gStats.dayStamp[i] == today) slot = i;
  }
  gStats.dayWords[slot] += words;
  saveStats();
}

}  // namespace tempad
