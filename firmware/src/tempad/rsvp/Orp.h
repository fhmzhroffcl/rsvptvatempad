#pragma once

#include <cctype>
#include <string>

// Spritz TABLE I ORP mapping from US 20140016867 A1, matching the Android TemPad app.
namespace tempad {
namespace rsvp {

inline bool isLetterOrDigit(unsigned char c) { return std::isalnum(c) != 0; }

inline void letterCoreRange(const std::string& token, int& start, int& end) {
  start = 0;
  end = static_cast<int>(token.size());
  while (start < end && !isLetterOrDigit(static_cast<unsigned char>(token[static_cast<size_t>(start)]))) start++;
  while (end > start && !isLetterOrDigit(static_cast<unsigned char>(token[static_cast<size_t>(end - 1)]))) end--;
}

inline int indexInCore(int coreLength) {
  if (coreLength <= 1) return 0;
  if (coreLength <= 5) return 1;
  if (coreLength <= 9) return 2;
  if (coreLength <= 13) return 3;
  return 4;
}

inline int focalIndex(const std::string& token) {
  if (token.empty()) return 0;
  int start = 0;
  int end = 0;
  letterCoreRange(token, start, end);
  if (start >= end) {
    const int mid = static_cast<int>(token.size()) / 2;
    const int last = static_cast<int>(token.size()) - 1;
    return mid < last ? mid : last;
  }
  const int coreLen = end - start;
  int inCore = indexInCore(coreLen);
  if (inCore > coreLen - 1) inCore = coreLen - 1;
  return start + inCore;
}

}  // namespace rsvp
}  // namespace tempad
