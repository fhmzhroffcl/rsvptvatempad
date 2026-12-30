#pragma once

#include <string>
#include <vector>

#include "activities/Activity.h"
#include "tempad/TemPadTva.h"
#include "util/ButtonNavigator.h"

class TemPadListActivity : public Activity {
 protected:
  ButtonNavigator buttonNavigator;
  int selected = 0;
  std::vector<std::string> rows;
  const char* titleEn;
  const char* titleBm;
  virtual void activate(int index) = 0;
  virtual void rebuild() = 0;

 public:
  TemPadListActivity(const char* name, const char* titleEn, const char* titleBm, GfxRenderer& renderer,
                     MappedInputManager& mappedInput);
  void onEnter() override;
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadBookPickerActivity final : public TemPadListActivity {
  std::vector<std::string> paths;
  void activate(int index) override;
  void rebuild() override;

 public:
  TemPadBookPickerActivity(GfxRenderer& renderer, MappedInputManager& mappedInput);
};

class TemPadTvaActivity final : public Activity {
  tempad::TvaSim sim;
  unsigned long lastTickMs = 0;
  bool alertLit = true;

 public:
  TemPadTvaActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadTva", renderer, mappedInput) {}
  void onEnter() override;
  void loop() override;
  void render(RenderLock&&) override;
  void preview(tempad::TvaScreen screen, int progress, bool alert);
  void selectEarth(int catalogIndex);
};

class TemPadGuideActivity final : public Activity {
  int page = 0;

 public:
  TemPadGuideActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadGuide", renderer, mappedInput) {}
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadStatsActivity final : public Activity {
 public:
  TemPadStatsActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadStats", renderer, mappedInput) {}
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadTimerActivity final : public Activity {
  bool running = false;
  bool onBreak = false;
  unsigned long endMs = 0;
  int remainSec = 0;

 public:
  TemPadTimerActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadTimer", renderer, mappedInput) {}
  void onEnter() override;
  void loop() override;
  void render(RenderLock&&) override;
  bool preventAutoSleep() override { return running; }
};

class TemPadQuotesActivity final : public TemPadListActivity {
  void activate(int index) override;
  void rebuild() override;

 public:
  TemPadQuotesActivity(GfxRenderer& renderer, MappedInputManager& mappedInput);
};

class TemPadSprintActivity final : public TemPadListActivity {
  void activate(int index) override;
  void rebuild() override;

 public:
  TemPadSprintActivity(GfxRenderer& renderer, MappedInputManager& mappedInput);
};

class TemPadClockActivity final : public Activity {
 public:
  TemPadClockActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadClock", renderer, mappedInput) {}
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadGameActivity final : public Activity {
  char guess[6] = {0};
  char target[6] = {0};
  int col = 0;
  int row = 0;
  char board[6][6] = {};
  uint8_t marks[6][5] = {};
  bool done = false;
  void reset();
  void submit();

 public:
  TemPadGameActivity(GfxRenderer& renderer, MappedInputManager& mappedInput);
  void onEnter() override;
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadAboutActivity final : public Activity {
 public:
  TemPadAboutActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadAbout", renderer, mappedInput) {}
  void loop() override;
  void render(RenderLock&&) override;
};

class TemPadSettingsActivity final : public TemPadListActivity {
  void activate(int index) override;
  void rebuild() override;

 public:
  TemPadSettingsActivity(GfxRenderer& renderer, MappedInputManager& mappedInput);
};
