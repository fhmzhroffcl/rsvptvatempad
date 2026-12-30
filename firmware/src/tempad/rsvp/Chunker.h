#pragma once

#include <string>
#include <vector>

#include "Orp.h"
#include "Timing.h"
#include "tempad/TemPadCjkText.h"

namespace tempad {
namespace rsvp {

struct Token {
  std::string text;
  int focalIndex = 0;
  int wordIndex = 0;
  int sentenceIndex = 0;
  int chapterIndex = 0;
  bool paragraphEnd = false;
  bool sentenceEnd = false;
};

struct Chunk {
  std::string display;
  int focalIndex = 0;
  int startWordIndex = 0;
  int endWordIndex = 0;
  bool paragraphEnd = false;
  bool sentenceEnd = false;
  int wordCount() const { return endWordIndex - startWordIndex + 1; }
};

inline Chunk singleChunk(const Token& token) {
  Chunk c;
  c.display = token.text;
  c.focalIndex = token.focalIndex;
  c.startWordIndex = token.wordIndex;
  c.endWordIndex = token.wordIndex;
  c.paragraphEnd = token.paragraphEnd;
  c.sentenceEnd = token.sentenceEnd;
  return c;
}

// chunkMode: 1, 2, 3, or 5 = phrase
inline Chunk chunkAt(const std::vector<Token>& tokens, int wordIndex, int chunkMode) {
  if (tokens.empty()) return Chunk{};
  const int i = std::max(0, std::min(static_cast<int>(tokens.size()) - 1, wordIndex));
  const Token& first = tokens[static_cast<size_t>(i)];
  if (cjk::containsCjk(first.text.c_str())) {
    // Chinese RSVP stays in short groups and stops at punctuation. No Latin phrase join.
    int end = i;
    std::string display = first.text;
    int chars = 0;
    const char* scan = first.text.c_str();
    while (*scan) {
      cjk::nextCodepoint(scan);
      chars++;
    }
    while (end + 1 < static_cast<int>(tokens.size()) && chars < 4) {
      const Token& next = tokens[static_cast<size_t>(end + 1)];
      if (next.chapterIndex != first.chapterIndex || !cjk::containsCjk(next.text.c_str())) break;
      if (cjk::isCjkPunctuation(cjk::nextCodepointPeek(next.text))) break;
      display += next.text;
      end++;
      const char* more = next.text.c_str();
      while (*more) {
        cjk::nextCodepoint(more);
        chars++;
      }
      if (next.sentenceEnd || next.paragraphEnd) break;
    }
    Chunk c;
    c.display = display;
    c.focalIndex = 0;
    c.startWordIndex = first.wordIndex;
    c.endWordIndex = tokens[static_cast<size_t>(end)].wordIndex;
    c.paragraphEnd = tokens[static_cast<size_t>(end)].paragraphEnd;
    c.sentenceEnd = tokens[static_cast<size_t>(end)].sentenceEnd;
    return c;
  }
  if (chunkMode <= 1 || first.sentenceEnd || first.paragraphEnd) return singleChunk(first);

  const bool phrase = chunkMode >= 5;
  const int maxWords = phrase ? 3 : chunkMode;
  const int maxChars = phrase ? 18 : 1000;
  if (!phrase && letterCount(first.text) > 10) return singleChunk(first);

  int end = i;
  std::string display = first.text;
  while (end + 1 < static_cast<int>(tokens.size()) && (end - i + 1) < maxWords) {
    const Token& next = tokens[static_cast<size_t>(end + 1)];
    if (next.chapterIndex != first.chapterIndex) break;
    if (!phrase && letterCount(next.text) > 10) break;
    const std::string candidate = display + " " + next.text;
    if (static_cast<int>(candidate.size()) > maxChars) break;
    display = candidate;
    end++;
    if (next.sentenceEnd || next.paragraphEnd || (phrase && isClauseBreak(next.text))) break;
  }
  if (end == i) return singleChunk(first);
  const Token& last = tokens[static_cast<size_t>(end)];
  Chunk c;
  c.display = display;
  c.focalIndex = first.focalIndex;
  c.startWordIndex = first.wordIndex;
  c.endWordIndex = last.wordIndex;
  c.paragraphEnd = last.paragraphEnd;
  c.sentenceEnd = last.sentenceEnd;
  return c;
}

inline int nextIndex(const std::vector<Token>& tokens, int wordIndex, int chunkMode) {
  const Chunk c = chunkAt(tokens, wordIndex, chunkMode);
  const int n = c.endWordIndex + 1;
  return n > static_cast<int>(tokens.size()) ? static_cast<int>(tokens.size()) : n;
}

}  // namespace rsvp
}  // namespace tempad
