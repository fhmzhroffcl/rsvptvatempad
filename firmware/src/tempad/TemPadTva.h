#pragma once

#include <string>
#include <vector>

namespace tempad {

struct Branch {
  const char* id;
  const char* nameEn;
  const char* nameBm;
  const char* universe;
  const char* nexusEn;
  const char* nexusBm;
  int variance;
  const char* coords;
  bool sacred;
};

struct GuideEntry {
  const char* titleEn;
  const char* titleBm;
  const char* bodyEn;
  const char* bodyBm;
};

const std::vector<Branch>& branches();
const std::vector<GuideEntry>& guidebook();

class TvaSim {
 public:
  int selected = 0;
  bool doorOpen = false;
  std::string lastEvent;
  const Branch& current() const;
  bool isPruned(int index) const;
  int activeCount() const;
  void select(int index);
  bool pruneSelected();
  void timeDoor();

 private:
  bool pruned_[8] = {};
};

}  // namespace tempad
