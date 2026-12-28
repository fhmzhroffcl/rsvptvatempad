#pragma once

#include <string>
#include <vector>

#include "Chunker.h"
#include "Orp.h"
#include "Timing.h"

namespace tempad {
namespace rsvp {

inline void splitWords(const std::string& paragraph, std::vector<std::string>& out) {
  std::string cur;
  for (char ch : paragraph) {
    if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
      if (!cur.empty()) {
        out.push_back(cur);
        cur.clear();
      }
    } else {
      cur.push_back(ch);
    }
  }
  if (!cur.empty()) out.push_back(cur);
}

inline void appendParagraphTokens(const std::string& paragraph, int chapterIndex, int& wordIndex, int& sentenceIndex,
                                  std::vector<Token>& tokens) {
  std::vector<std::string> words;
  splitWords(paragraph, words);
  for (size_t w = 0; w < words.size(); ++w) {
    Token t;
    t.text = words[w];
    t.focalIndex = focalIndex(t.text);
    t.wordIndex = wordIndex++;
    t.sentenceIndex = sentenceIndex;
    t.chapterIndex = chapterIndex;
    t.paragraphEnd = w + 1 == words.size();
    t.sentenceEnd = isSentenceEnd(t.text);
    tokens.push_back(std::move(t));
    if (tokens.back().sentenceEnd || tokens.back().paragraphEnd) sentenceIndex++;
  }
}

inline std::vector<Token> tokenizeText(const std::string& text, int chapterIndex, int wordIndexBase = 0) {
  std::vector<Token> tokens;
  int wordIndex = wordIndexBase;
  int sentenceIndex = 0;
  std::string para;
  auto flush = [&]() {
    // trim
    size_t a = 0;
    while (a < para.size() && (para[a] == ' ' || para[a] == '\n' || para[a] == '\r' || para[a] == '\t')) a++;
    size_t b = para.size();
    while (b > a && (para[b - 1] == ' ' || para[b - 1] == '\n' || para[b - 1] == '\r' || para[b - 1] == '\t')) b--;
    if (b > a) appendParagraphTokens(para.substr(a, b - a), chapterIndex, wordIndex, sentenceIndex, tokens);
    para.clear();
  };
  for (size_t i = 0; i < text.size(); ++i) {
    const char c = text[i];
    if (c == '\n' && i + 1 < text.size() && text[i + 1] == '\n') {
      flush();
      while (i + 1 < text.size() && text[i + 1] == '\n') i++;
    } else if (c == '\n' || c == '\r') {
      para.push_back(' ');
    } else {
      para.push_back(c);
    }
  }
  flush();
  return tokens;
}

inline int countWords(const std::string& text) {
  int n = 0;
  bool in = false;
  for (char ch : text) {
    if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
      in = false;
    } else if (!in) {
      in = true;
      n++;
    }
  }
  return n;
}

}  // namespace rsvp
}  // namespace tempad
