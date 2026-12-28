#pragma once

#include <string>
#include <vector>

#include "activities/Activity.h"
#include "tempad/TemPadBook.h"
#include "tempad/rsvp/Chunker.h"

class TemPadRsvpActivity final : public Activity {
  std::string bookPath;
  tempad::BookSource book;
  std::vector<tempad::rsvp::Token> window;
  int windowStart = 0;
  int wordIndex = 0;
  bool playing = false;
  bool scrubbing = false;
  unsigned long nextTickMs = 0;
  unsigned long sessionStartMs = 0;
  int wordsThisSession = 0;
  int playWords = 0;
  std::string status;
  bool sprint = false;
  int sprintSeconds = 0;
  unsigned long sprintEndMs = 0;

 public:
  TemPadRsvpActivity(GfxRenderer& renderer, MappedInputManager& mappedInput, std::string path, bool sprintMode = false,
                     int sprintSecs = 0);
  void onEnter() override;
  void onExit() override;
  void loop() override;
  void render(RenderLock&&) override;
  bool preventAutoSleep() override { return playing; }
  bool skipLoopDelay() override { return playing; }

 private:
  bool ensureWindow();
  void togglePlay();
  void stepWpm(int delta);
  void jumpSentence(int dir);
  void jumpParagraph(int dir);
  void jumpWord(int dir);
  void saveQuote();
  void persist();
  void drawOrp(const tempad::rsvp::Chunk& chunk);
  void drawTimeline();
  int localIndex() const;
};
