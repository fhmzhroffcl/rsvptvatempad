#pragma once

#include <algorithm>

namespace tempad {
namespace rsvp {

constexpr int WORDS_PER_PAGE = 250;
constexpr int MAX_VISIBLE_STRANDS = 72;

inline int estimatedPages(int wordCount) {
  if (wordCount <= 0) return 1;
  return std::max(1, (wordCount + WORDS_PER_PAGE - 1) / WORDS_PER_PAGE);
}

inline int clampPage(int currentPage, int pageCount) {
  const int pages = std::max(1, pageCount);
  return std::max(1, std::min(pages, currentPage));
}

inline int unreadCount(int currentPage, int pageCount) {
  const int pages = std::max(1, pageCount);
  const int current = clampPage(currentPage, pages);
  return std::max(0, pages - current);
}

inline int currentPageForWord(int wordIndex, int wordCount, int explicitPageCount = 0) {
  const int pages = explicitPageCount > 0 ? explicitPageCount : estimatedPages(wordCount);
  if (wordCount <= 1) return 1;
  const int i = std::max(0, std::min(wordCount - 1, wordIndex));
  const float ratio = static_cast<float>(i) / static_cast<float>(wordCount - 1);
  const int page = 1 + static_cast<int>(ratio * static_cast<float>(pages - 1));
  return clampPage(page, pages);
}

inline int percentForWord(int wordIndex, int wordCount) {
  if (wordCount <= 1) return wordCount == 1 ? 100 : 0;
  const int i = std::max(0, std::min(wordCount - 1, wordIndex));
  return std::max(0, std::min(100, static_cast<int>((i * 100.0f) / (wordCount - 1))));
}

// Even sample of unread pages ahead of the cursor, capped for e-ink.
inline int visibleUnreadPages(int currentPage, int pageCount, int* out, int maxVisible = MAX_VISIBLE_STRANDS) {
  const int pages = std::max(1, pageCount);
  const int current = clampPage(currentPage, pages);
  if (current >= pages || maxVisible <= 0) return 0;
  const int unread = pages - current;
  if (unread <= maxVisible) {
    for (int i = 0; i < unread; ++i) out[i] = current + 1 + i;
    return unread;
  }
  const int last = unread - 1;
  int write = 0;
  for (int i = 0; i < maxVisible; ++i) {
    const int idx = (maxVisible == 1) ? 0 : static_cast<int>((static_cast<long>(i) * last) / (maxVisible - 1));
    const int page = current + 1 + idx;
    if (write == 0 || out[write - 1] != page) out[write++] = page;
  }
  return write;
}

inline float pageProgress(int page, int pageCount) {
  const int pages = std::max(1, pageCount);
  if (pages <= 1) return 0.f;
  const int p = clampPage(page, pages);
  return static_cast<float>(p - 1) / static_cast<float>(pages - 1);
}

}  // namespace rsvp
}  // namespace tempad
