#pragma once

#include <string>

#include "TemPadL10n.h"

namespace tempad {

struct State {
  Lang language = Lang::En;
  int wpm = 260;
  int chunkMode = 1;  // 1,2,3,5
  int pauseWeight = 2;
  bool warmup = true;
  std::string lastBook;
  int lastWord = 0;
  int sprintBest1 = 0;
  int sprintBest3 = 0;
  int focusMin = 25;
  int breakMin = 5;
  bool reducedMotion = false;
};

State& state();
void loadState();
void saveState();
void applyLanguage();

}  // namespace tempad
