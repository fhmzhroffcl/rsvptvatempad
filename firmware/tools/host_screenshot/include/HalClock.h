#pragma once
#include <ctime>
class HalClock {
 public:
  bool isAvailable() const { return false; }
  bool utcNow(time_t&) const { return false; }
};
inline HalClock halClock;
