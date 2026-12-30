#include <cassert>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

#include "../../src/tempad/TemPadCjkText.h"
#include "../../src/tempad/TemPadTva.h"
#include "../../src/tempad/rsvp/Tokenizer.h"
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

static void testEarthCatalog() {
  CHECK(tempad::kEarthCount == 52);
  CHECK(std::strcmp(tempad::earthAt(0).designation, "EARTH-616") == 0);
  CHECK(tempad::earthAt(0).sacred);
  CHECK(std::strcmp(tempad::earthAt(3).designation, "EARTH-828") == 0);
  CHECK(tempad::earthAt(3).catalogStatus == tempad::EarthStatus::Destroyed);
  CHECK(std::strcmp(tempad::earthAt(51).designation, "EARTH-4290001") == 0);
  CHECK(tempad::kGuideCount == 9);
  CHECK(std::strncmp(tempad::guideAt(0).titleEn, "01", 2) == 0);
  CHECK(tempad::incursionShouldPop(9999, false) == false);
  CHECK(tempad::incursionShouldPop(10000, false) == true);
  CHECK(tempad::incursionShouldPop(10000, true) == false);

  tempad::TvaSim sim;
  sim.begin(0);
  CHECK(sim.screen == tempad::TvaScreen::Search);
  sim.tick(2000);
  CHECK(sim.screen == tempad::TvaScreen::Monitor);
  CHECK(sim.pruneSelected() == false);
  sim.select(27);
  CHECK(std::strcmp(tempad::earthAt(27).id, "noor") == 0);
  CHECK(sim.pruneSelected() == true);
  CHECK(sim.statusOf(27) == tempad::EarthStatus::Pruned);
  CHECK(sim.fieldPrunedCount() == 1);
  sim.openTimeDoor();
  CHECK(sim.screen == tempad::TvaScreen::Timeline);
  CHECK(sim.filterCount() > 7);
  sim.setFilter(tempad::EarthFilter::Comics);
  CHECK(sim.filterCount() == 7);
  CHECK(tempad::earthIsComics(sim.current()));
  sim.setFilter(tempad::EarthFilter::Pruned);
  CHECK(sim.filterCount() > 20);
  sim.setFilter(tempad::EarthFilter::Mcu);
  sim.select(27);
  sim.stepEarth(1);
  CHECK(sim.selected == 28);
  sim.rotate(1);
  CHECK(sim.globeStep >= 0 && sim.globeStep < tempad::kGlobeSteps);
  int a = 0, b = 0;
  sim.incursionPair(a, b);
  CHECK(std::strcmp(tempad::earthAt(a).id, "e616") == 0);
  CHECK(std::strcmp(tempad::earthAt(b).id, "e828") == 0);
  sim.backToReality();
  CHECK(sim.exitRequested);

  tempad::TvaSim door;
  door.selectCatalog(0);
  CHECK(door.catalogIndex() == 0);
  for (int i = 0; i < tempad::kEarthCount; ++i) door.stepCatalog(1);
  CHECK(door.catalogIndex() == 0);
  door.stepCatalog(-1);
  CHECK(door.catalogIndex() == tempad::kEarthCount - 1);
}

static void testChineseText() {
  std::string gbk;
  gbk.push_back(static_cast<char>(0xC4));
  gbk.push_back(static_cast<char>(0xE3));
  gbk.push_back(static_cast<char>(0xBA));
  gbk.push_back(static_cast<char>(0xC3));
  CHECK(tempad::cjk::decodeToUtf8(gbk) == "你好");
  CHECK(tempad::cjk::decodeToUtf8("道德经") == "道德经");
  std::string four;
  four.push_back(static_cast<char>(0x95));
  four.push_back(static_cast<char>(0x32));
  four.push_back(static_cast<char>(0x82));
  four.push_back(static_cast<char>(0x36));
  const std::string decoded = tempad::cjk::decodeToUtf8(four);
  const char* p = decoded.c_str();
  CHECK(tempad::cjk::nextCodepoint(p) == 0x20000);
  CHECK(tempad::cjk::prefersTraditional("繁體中文"));
  CHECK(!tempad::cjk::prefersTraditional("简体中文"));
  auto tokens = tempad::rsvp::tokenizeText("道可道，非常道。 Hello", 0);
  CHECK(tokens.size() >= 4);
  CHECK(tokens[0].text == "道可");
  CHECK(tokens[1].text == "道");
  CHECK(tokens[2].text == "，");
  auto chunk = tempad::rsvp::chunkAt(tokens, 0, 3);
  CHECK(chunk.display.find(' ') == std::string::npos);
  CHECK(tempad::cjk::containsCjk(chunk.display.c_str()));
  const uint8_t latin[] = {'C', 'a', 'f', 0xE9, ' ', 'n', 'a', 0xEF, 'v', 'e'};
  CHECK(tempad::cjk::sniffEncoding(latin, sizeof(latin)) == tempad::cjk::TextEncoding::Windows1252);
  const uint8_t gbkBytes[] = {0xC4, 0xE3, 0xBA, 0xC3};
  CHECK(tempad::cjk::sniffEncoding(gbkBytes, sizeof(gbkBytes)) == tempad::cjk::TextEncoding::Gb18030);
  CHECK(tempad::cjk::sniffEncoding(reinterpret_cast<const uint8_t*>("hello"), 5) == tempad::cjk::TextEncoding::Utf8);
  CHECK(tempad::cjk::noLineStart(0x3002));
  CHECK(tempad::cjk::noLineEnd(0x300C));
}

int main() {
  testOrp();
  testTokenizer();
  testTimeline();
  testChunkerTiming();
  testStatsPersistenceFormat();
  testEarthCatalog();
  testChineseText();
  if (gFails) {
    std::fprintf(stderr, "%d checks failed\n", gFails);
    return 1;
  }
  std::puts("tempad tests passed");
  return 0;
}
