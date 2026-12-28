#include <cassert>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#include "../../src/tempad/rsvp/Chunker.h"
#include "../../src/tempad/rsvp/Orp.h"
#include "../../src/tempad/rsvp/Timeline.h"
#include "../../src/tempad/rsvp/Timing.h"
#include "../../src/tempad/rsvp/Tokenizer.h"

static int gFails = 0;
#define CHECK(cond)                                                                          \
  do {                                                                                       \
    if (!(cond)) {                                                                           \
      std::fprintf(stderr, "FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond);                    \
      gFails++;                                                                              \
    }                                                                                        \
  } while (0)

static void testOrp() {
  CHECK(tempad::rsvp::focalIndex("I") == 0);
  CHECK(tempad::rsvp::focalIndex("to") == 1);
  CHECK(tempad::rsvp::focalIndex("read") == 1);
  CHECK(tempad::rsvp::focalIndex("branch") == 2);
  CHECK(tempad::rsvp::focalIndex("timeline") == 2);
  CHECK(tempad::rsvp::focalIndex("recognition") == 3);
  CHECK(tempad::rsvp::focalIndex("\"Hello\"") == 2);  // core Hello, length 5 -> index 1, plus quote
}

static void testTokenizer() {
  const auto tokens = tempad::rsvp::tokenizeText("The Sacred Timeline holds.\n\nPrune the branch.", 0, 0);
  CHECK(tokens.size() == 7);
  CHECK(tokens[0].text == "The");
  CHECK(tokens[3].sentenceEnd);
  CHECK(tokens[3].paragraphEnd);
  CHECK(tokens[4].paragraphEnd == false);
  CHECK(tokens.back().text == "branch.");
  CHECK(tokens.back().paragraphEnd);
  CHECK(tempad::rsvp::countWords("one two  three") == 3);
}

static void testTimeline() {
  CHECK(tempad::rsvp::estimatedPages(0) == 1);
  CHECK(tempad::rsvp::estimatedPages(250) == 1);
  CHECK(tempad::rsvp::estimatedPages(251) == 2);
  CHECK(tempad::rsvp::unreadCount(1, 10) == 9);
  CHECK(tempad::rsvp::unreadCount(10, 10) == 0);
  int out[72];
  const int n = tempad::rsvp::visibleUnreadPages(1, 10, out, 72);
  CHECK(n == 9);
  CHECK(out[0] == 2);
  CHECK(out[8] == 10);
  const int capped = tempad::rsvp::visibleUnreadPages(1, 200, out, 8);
  CHECK(capped <= 8);
  CHECK(capped >= 1);
  CHECK(out[0] == 2);
  CHECK(tempad::rsvp::currentPageForWord(0, 500) == 1);
  CHECK(tempad::rsvp::percentForWord(0, 1) == 100);
}

static void testChunkerTiming() {
  auto tokens = tempad::rsvp::tokenizeText("alpha beta gamma delta.", 0, 0);
  const auto one = tempad::rsvp::chunkAt(tokens, 0, 1);
  CHECK(one.display == "alpha");
  const auto two = tempad::rsvp::chunkAt(tokens, 0, 2);
  CHECK(two.wordCount() == 2);
  CHECK(tempad::rsvp::clampWpm(10) == 150);
  CHECK(tempad::rsvp::clampWpm(2000) == 900);
  CHECK(tempad::rsvp::delayMs("word", 300, false) >= 40);
}

// Persistence format used by TemPadStats: key=value lines on SD.
static void testStatsPersistenceFormat() {
  const char* blob =
      "seconds=120\nbooks=2\npages=40\nwords=9000\navg=280\npeak=410\nstreak=5\nday=20261228\n"
      "d0=20261222\nw0=100\nd6=20261228\nw6=800\n";
  unsigned seconds = 0, books = 0, words = 0, peak = 0, streak = 0, day = 0, w6 = 0;
  const char* p = blob;
  char line[64];
  while (*p) {
    size_t n = 0;
    while (*p && *p != '\n' && n + 1 < sizeof(line)) line[n++] = *p++;
    line[n] = 0;
    if (*p == '\n') p++;
    char* eq = std::strchr(line, '=');
    if (!eq) continue;
    *eq = 0;
    const unsigned v = static_cast<unsigned>(std::atoi(eq + 1));
    if (std::strcmp(line, "seconds") == 0) seconds = v;
    else if (std::strcmp(line, "books") == 0) books = v;
    else if (std::strcmp(line, "words") == 0) words = v;
    else if (std::strcmp(line, "peak") == 0) peak = v;
    else if (std::strcmp(line, "streak") == 0) streak = v;
    else if (std::strcmp(line, "day") == 0) day = v;
    else if (std::strcmp(line, "w6") == 0) w6 = v;
  }
  CHECK(seconds == 120);
  CHECK(books == 2);
  CHECK(words == 9000);
  CHECK(peak == 410);
  CHECK(streak == 5);
  CHECK(day == 20261228);
  CHECK(w6 == 800);
}

int main() {
  testOrp();
  testTokenizer();
  testTimeline();
  testChunkerTiming();
  testStatsPersistenceFormat();
  if (gFails) {
    std::fprintf(stderr, "%d checks failed\n", gFails);
    return 1;
  }
  std::puts("tempad tests passed");
  return 0;
}
