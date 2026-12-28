#pragma once

#include <cstdint>

namespace tempad {

struct Stats {
  uint32_t secondsRead = 0;
  uint32_t booksFinished = 0;
  uint32_t pagesRead = 0;
  uint32_t wordsRead = 0;
  uint32_t avgWpm = 0;
  uint32_t peakWpm = 0;
  uint32_t streakDays = 0;
  uint32_t lastDay = 0;  // YYYYMMDD
  uint32_t dayWords[7] = {0, 0, 0, 0, 0, 0, 0};
  uint32_t dayStamp[7] = {0, 0, 0, 0, 0, 0, 0};
};

Stats& stats();
void loadStats();
void saveStats();
void noteReading(uint32_t seconds, uint32_t words, uint32_t pages, int wpm, bool finishedBook);
uint32_t todayStamp();

}  // namespace tempad
