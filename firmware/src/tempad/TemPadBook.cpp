#include "TemPadBook.h"

#include <Epub.h>
#include <FsHelpers.h>
#include <HalStorage.h>
#include <Logging.h>

#include <algorithm>
#include <cstdio>

#include "TemPadCjkText.h"
#include "TemPadState.h"
#include "activities/reader/EpubReaderUtils.h"
#include "rsvp/Timeline.h"
#include "rsvp/Tokenizer.h"
#include "util/HtmlToPlainText.h"

namespace tempad {
namespace {

constexpr size_t kMaxChapterBytes = 96 * 1024;
constexpr const char* kCacheDir = "/.crosspoint";

std::string hashPath(const std::string& path) {
  uint32_t h = 2166136261u;
  for (unsigned char c : path) {
    h ^= c;
    h *= 16777619u;
  }
  char buf[16];
  std::snprintf(buf, sizeof(buf), "%08x", h);
  return buf;
}

bool readCapped(const std::string& path, std::string& out, size_t cap) {
  HalFile f;
  if (!Storage.openFileForRead("TMPD", path, f)) return false;
  const size_t n = std::min(cap, f.size());
  out.assign(n, '\0');
  if (n > 0 && f.read(&out[0], n) != static_cast<int>(n)) {
    f.close();
    return false;
  }
  f.close();
  return true;
}

}  // namespace

bool BookSource::open(const std::string& path) {
  close();
  path_ = path;
  if (FsHelpers::hasTxtExtension(path) || FsHelpers::hasMarkdownExtension(path)) {
    txt_ = true;
    return loadTxt();
  }
  if (FsHelpers::hasEpubExtension(path)) {
    txt_ = false;
    return loadEpub();
  }
  return false;
}

void BookSource::close() {
  opened_ = false;
  wordCount_ = 0;
  chapterStarts_.clear();
  chapterText_.clear();
  title_.clear();
}

int BookSource::chapterForWord(int word) const {
  int ch = 0;
  for (size_t i = 0; i < chapterStarts_.size(); ++i) {
    if (chapterStarts_[i] <= word) ch = static_cast<int>(i);
  }
  return ch;
}

int BookSource::chapterStart(int chapter) const {
  if (chapterStarts_.empty()) return 0;
  if (chapter < 0) chapter = 0;
  if (chapter >= static_cast<int>(chapterStarts_.size())) chapter = static_cast<int>(chapterStarts_.size()) - 1;
  return chapterStarts_[static_cast<size_t>(chapter)];
}

bool BookSource::loadTxt() {
  HalFile file;
  if (!Storage.openFileForRead("TMPD", path_, file)) return false;
  uint8_t sample[2048];
  const int sampleN = file.read(sample, sizeof(sample));
  const auto encoding = cjk::sniffEncoding(sample, sampleN > 0 ? static_cast<size_t>(sampleN) : 0);
  file.seek(0);
  std::string text;
  constexpr size_t kCap = 192 * 1024;
  if (encoding == cjk::TextEncoding::Utf8) {
    const size_t n = std::min(kCap, file.size());
    text.assign(n, '\0');
    if (n > 0 && file.read(&text[0], n) != static_cast<int>(n)) {
      file.close();
      return false;
    }
    text.resize(cjk::trimIncompleteTail(text, encoding));
    if (text.size() >= 3 && static_cast<unsigned char>(text[0]) == 0xEF && static_cast<unsigned char>(text[1]) == 0xBB &&
        static_cast<unsigned char>(text[2]) == 0xBF) {
      text.erase(0, 3);
    }
  } else {
    std::string carry;
    uint8_t chunk[1024];
    while (text.size() < kCap) {
      const int n = file.read(chunk, sizeof(chunk));
      if (n <= 0) break;
      cjk::decodeChunk(encoding, chunk, static_cast<size_t>(n), carry, text, false);
    }
    const uint8_t empty = 0;
    cjk::decodeChunk(encoding, &empty, 0, carry, text, true);
    if (text.size() > kCap) text.resize(cjk::trimIncompleteTail(text.substr(0, kCap), cjk::TextEncoding::Utf8));
  }
  file.close();
  if (text.empty()) return false;
  title_ = path_;
  const auto slash = title_.find_last_of('/');
  if (slash != std::string::npos) title_ = title_.substr(slash + 1);
  chapterText_.push_back(std::move(text));
  chapterStarts_.push_back(0);
  wordCount_ = rsvp::countWords(chapterText_[0]);
  opened_ = wordCount_ > 0;
  return opened_;
}

bool BookSource::loadEpub() {
  Epub epub(path_, kCacheDir);
  if (!epub.load(true, true)) return false;
  title_ = epub.getTitle().empty() ? path_ : epub.getTitle();
  const int spines = epub.getSpineItemsCount();
  Storage.ensureDirectoryExists("/tempad");
  Storage.ensureDirectoryExists("/tempad/books");
  const std::string dir = std::string("/tempad/books/") + hashPath(path_);
  Storage.ensureDirectoryExists(dir.c_str());

  int words = 0;
  for (int i = 0; i < spines; ++i) {
    const auto item = epub.getSpineItem(i);
    char name[32];
    std::snprintf(name, sizeof(name), "/ch%d.txt", i);
    const std::string cache = dir + name;
    std::string plain;
    if (Storage.exists(cache.c_str())) {
      readCapped(cache, plain, kMaxChapterBytes);
    } else {
      size_t size = 0;
      uint8_t* bytes = epub.readItemContentsToBytes(item.href, &size, true);
      if (!bytes) continue;
      std::string html(reinterpret_cast<char*>(bytes), size);
      free(bytes);
      if (html.size() > kMaxChapterBytes) html.resize(kMaxChapterBytes);
      plain = htmlToPlainText(std::move(html), '\0');
      Storage.writeFile(cache.c_str(), String(plain.c_str()));
    }
    chapterStarts_.push_back(words);
    words += rsvp::countWords(plain);
    chapterText_.push_back(std::move(plain));
  }
  wordCount_ = words;
  opened_ = wordCount_ > 0 && !chapterText_.empty();
  return opened_;
}

bool BookSource::loadWindow(int wordIndex, int radius, std::vector<rsvp::Token>& out, int& windowStart) {
  out.clear();
  if (!opened_ || chapterText_.empty()) return false;
  if (wordIndex < 0) wordIndex = 0;
  if (wordIndex >= wordCount_) wordIndex = wordCount_ - 1;
  const int ch = chapterForWord(wordIndex);
  const int chStart = chapterStart(ch);
  auto tokens = rsvp::tokenizeText(chapterText_[static_cast<size_t>(ch)], ch, chStart);
  if (tokens.empty()) return false;
  const int local = wordIndex - chStart;
  const int from = std::max(0, local - radius);
  const int to = std::min(static_cast<int>(tokens.size()), local + radius + 1);
  windowStart = tokens[static_cast<size_t>(from)].wordIndex;
  for (int i = from; i < to; ++i) out.push_back(tokens[static_cast<size_t>(i)]);
  return !out.empty();
}

void BookSource::saveReaderProgress(int wordIndex) {
  state().lastBook = path_;
  state().lastWord = wordIndex;
  saveState();
  if (txt_) {
    Epub epub(path_, kCacheDir);
    if (epub.load(true, true)) {
      const int pages = std::max(1, rsvp::estimatedPages(wordCount_));
      const int page = rsvp::currentPageForWord(wordIndex, wordCount_, pages);
      EpubReaderUtils::saveProgress(epub, 0, std::max(0, page - 1), pages);
    }
    return;
  }
  Epub epub(path_, kCacheDir);
  if (!epub.load(false, true) && !epub.load(true, true)) return;
  const int ch = chapterForWord(wordIndex);
  EpubReaderUtils::saveProgress(epub, ch, 0, 0);
}

}  // namespace tempad
