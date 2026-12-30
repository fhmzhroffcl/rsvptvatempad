#pragma once

#include <cstdint>

namespace tempad {

enum class EarthStatus : uint8_t { Sacred = 0, Active = 1, Pruned = 2, Incursion = 3, Destroyed = 4 };

enum class EarthFilter : uint8_t { Mcu = 0, Comics = 1, Pruned = 2 };

enum class TvaScreen : uint8_t {
  Search = 0,
  Monitor,
  Lineup,
  Archive,
  Incursion,
  Timeline,
  Guide,
  Identity,
  Chrono,
  Download
};

struct EarthRecord {
  const char* id;
  const char* designation;
  const char* nameEn;
  const char* nameBm;
  const char* sourceEn;
  const char* sourceBm;
  EarthStatus catalogStatus;
  const char* nexusEn;
  const char* nexusBm;
  bool sacred;
  int globeSeed;
};

struct GuideEntry {
  const char* titleEn;
  const char* titleBm;
  const char* bodyEn;
  const char* bodyBm;
};

constexpr int kEarthCount = 52;
constexpr int kGuideCount = 9;
constexpr int kGlobeSteps = 8;
constexpr unsigned long kIncursionIntervalMs = 10000;

const EarthRecord& earthAt(int index);
bool earthIsComics(const EarthRecord& earth);
bool earthLostCatalog(const EarthRecord& earth);
const GuideEntry& guideAt(int index);
const char* earthName(const EarthRecord& earth);
const char* earthSource(const EarthRecord& earth);
const char* earthNexus(const EarthRecord& earth);
const char* statusLabel(EarthStatus status);
void earthCoordinates(const EarthRecord& earth, char* out, int outLen);
int earthVariance(const EarthRecord& earth);
bool incursionShouldPop(unsigned long elapsedMs, bool alertShowing);

class TvaSim {
 public:
  int selected = 0;  // index within the active filter
  EarthFilter filter = EarthFilter::Mcu;
  bool reducedMotion = false;
  int animStep = 0;
  int globeStep = 0;
  int guideIndex = 0;
  int program = 0;
  int progress = 0;
  TvaScreen screen = TvaScreen::Search;
  bool alertShowing = false;
  bool exitRequested = false;
  const char* lastEvent = "";

  void begin(unsigned long nowMs);
  void tick(unsigned long nowMs);
  int catalogIndex() const;
  int filterCount() const;
  int catalogAtFilter(int filterIndex) const;
  const EarthRecord& current() const;
  EarthStatus statusOf(int catalogIndex) const;
  void setFilter(EarthFilter next);
  void cycleFilter();
  void stepAnim();
  bool isFieldPruned(int index) const;
  int fieldPrunedCount() const;
  int catalogPrunedCount() const;
  void select(int index);
  void stepEarth(int delta);
  void stepCatalog(int delta);
  void selectCatalog(int catalogIndex);
  void rotate(int delta);
  void open(TvaScreen next);
  bool pruneSelected();
  void openTimeDoor();
  void openArchive();
  void backToReality();
  void popIncursion();
  void openIncursion();
  void dismissAlert();
  void stepGuide(int delta);
  void incursionPair(int& a, int& b) const;
  void preview(TvaScreen next, int progressValue, bool alert);

 private:
  bool pruned_[kEarthCount] = {};
  unsigned long phaseAt_ = 0;
  unsigned long alertAt_ = 0;
};

}  // namespace tempad
