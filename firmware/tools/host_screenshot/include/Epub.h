#pragma once
#include <cstdint>
#include <string>
struct SpineItem {
  std::string href;
};
class Epub {
 public:
  Epub(const std::string&, const char*) {}
  bool load(bool, bool) { return false; }
  std::string getTitle() const { return {}; }
  int getSpineItemsCount() const { return 0; }
  SpineItem getSpineItem(int) const { return {}; }
  uint8_t* readItemContentsToBytes(const std::string&, size_t*, bool) { return nullptr; }
};
