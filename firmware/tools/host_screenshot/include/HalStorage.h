#pragma once

#include <cstdio>
#include <string>

#include "Arduino.h"

class HalFile {
  FILE* fp = nullptr;

 public:
  HalFile() = default;
  explicit HalFile(FILE* f) : fp(f) {}
  HalFile(HalFile&& o) noexcept : fp(o.fp) { o.fp = nullptr; }
  HalFile& operator=(HalFile&& o) noexcept {
    if (this != &o) {
      close();
      fp = o.fp;
      o.fp = nullptr;
    }
    return *this;
  }
  HalFile(const HalFile&) = delete;
  HalFile& operator=(const HalFile&) = delete;
  size_t size();
  size_t fileSize() { return size(); }
  int read(void* buf, size_t count);
  bool seek(size_t pos);
  bool seekSet(size_t pos) { return seek(pos); }
  bool seekCur(int64_t offset);
  size_t position() const;
  bool close();
};

class HalStorage {
 public:
  bool ensureDirectoryExists(const char* path);
  bool exists(const char* path);
  String readFile(const char* path);
  bool writeFile(const char* path, const String& content);
  bool openFileForRead(const char* moduleName, const char* path, HalFile& file);
  bool openFileForRead(const char* moduleName, const std::string& path, HalFile& file);
};

extern HalStorage Storage;
void hostSetSdRoot(const char* root);
