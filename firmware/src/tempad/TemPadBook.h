#pragma once

#include <string>
#include <vector>

#include "rsvp/Chunker.h"

namespace tempad {

class BookSource {
 public:
  bool open(const std::string& path);
  void close();
  bool isOpen() const { return opened_; }
  const std::string& path() const { return path_; }
  const std::string& title() const { return title_; }
  int wordCount() const { return wordCount_; }
  int chapterCount() const { return static_cast<int>(chapterStarts_.size()); }
  int chapterForWord(int word) const;
  int chapterStart(int chapter) const;
  // Load a window of tokens around wordIndex. Returns tokens with absolute wordIndex.
  bool loadWindow(int wordIndex, int radius, std::vector<rsvp::Token>& out, int& windowStart);
  void saveReaderProgress(int wordIndex);

 private:
  bool opened_ = false;
  bool txt_ = false;
  std::string path_;
  std::string title_;
  int wordCount_ = 0;
  std::vector<int> chapterStarts_;
  std::vector<std::string> chapterText_;
  bool loadTxt();
  bool loadEpub();
};

}  // namespace tempad
