#pragma once

#include <algorithm>
#include <string>

namespace tempad {
namespace rsvp {

constexpr int MIN_WPM = 150;
constexpr int MAX_WPM = 900;
constexpr int DEFAULT_WPM = 260;
constexpr int WPM_STEP = 20;
constexpr int WARMUP_WORDS = 15;

inline int clampWpm(int wpm) { return std::max(MIN_WPM, std::min(MAX_WPM, wpm)); }

inline long baseDelayMs(int wpm) {
  const long d = 60000L / clampWpm(wpm);
  return d < 1 ? 1 : d;
}

inline int letterCount(const std::string& token) {
  int n = 0;
  for (unsigned char c : token) {
    if (std::isalnum(c)) n++;
  }
  return n;
}

inline bool endsWithAny(const std::string& token, const char* chars) {
  if (token.empty()) return false;
  const char last = token.back();
  for (const char* p = chars; *p; ++p) {
    if (last == *p) return true;
  }
  if (token.size() >= 2) {
    const char prev = token[token.size() - 2];
    const bool closer = last == '"' || last == '\'' || last == ')' || last == ']';
    if (closer) {
      for (const char* p = chars; *p; ++p) {
        if (prev == *p) return true;
      }
    }
  }
  return false;
}

inline bool isSentenceEnd(const std::string& token) { return endsWithAny(token, ".!?"); }

inline bool isClauseBreak(const std::string& token) { return endsWithAny(token, ",;:"); }

inline float delayMultiplier(const std::string& token, bool paragraphEnd, int chunkWords, int pauseWeight) {
  // pauseWeight: 0 off, 1 mild, 2 normal, 3 heavy
  if (pauseWeight == 0) return chunkWords >= 2 ? 1.10f : 1.0f;
  const float scale = pauseWeight == 1 ? 0.55f : (pauseWeight == 3 ? 1.55f : 1.0f);
  float extra = 0.f;
  const int letters = letterCount(token);
  if (letters > 13) extra += 0.6f;
  else if (letters > 8) extra += 0.3f;
  if (isSentenceEnd(token)) extra += 1.2f;
  else if (isClauseBreak(token)) extra += 0.5f;
  if (paragraphEnd) extra += 1.5f;
  float m = 1.0f + extra * scale;
  if (chunkWords >= 2) m *= 1.0f + 0.15f * scale;
  return m;
}

inline int warmupWpm(int targetWpm, int wordsIntoPlay, bool enabled) {
  const int target = clampWpm(targetWpm);
  if (!enabled || wordsIntoPlay >= WARMUP_WORDS) return target;
  const float t = static_cast<float>(wordsIntoPlay < 0 ? 0 : wordsIntoPlay) / static_cast<float>(WARMUP_WORDS);
  const float factor = 0.60f + 0.40f * t;
  return clampWpm(static_cast<int>(target * factor));
}

inline long delayMs(const std::string& token, int wpm, bool paragraphEnd, int chunkWords = 1, int pauseWeight = 2) {
  const float raw = static_cast<float>(baseDelayMs(wpm)) * delayMultiplier(token, paragraphEnd, chunkWords, pauseWeight);
  const long ms = static_cast<long>(raw);
  return ms < 40 ? 40 : ms;
}

}  // namespace rsvp
}  // namespace tempad
