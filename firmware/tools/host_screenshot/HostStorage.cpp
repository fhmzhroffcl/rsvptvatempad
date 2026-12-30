#include "HalStorage.h"
#include "RecentBooksStore.h"

#include <sys/stat.h>

#include <fstream>
#include <sstream>
#include <string>

namespace {
std::string gRoot = ".";

std::string mapPath(const char* path) {
  std::string p = path ? path : "";
  if (!p.empty() && p[0] == '/') p.erase(p.begin());
  return gRoot + "/" + p;
}

void mkdirp(const std::string& path) {
  std::string cur;
  for (size_t i = 0; i < path.size(); ++i) {
    cur.push_back(path[i]);
    if (path[i] == '/' || i + 1 == path.size()) {
      if (cur.size() > 1) mkdir(cur.c_str(), 0755);
    }
  }
}
}  // namespace

HalStorage Storage;
RecentBooksStore RECENT_BOOKS;

void hostSetSdRoot(const char* root) { gRoot = root ? root : "."; }

size_t HalFile::size() {
  if (!fp) return 0;
  const long cur = ftell(fp);
  fseek(fp, 0, SEEK_END);
  const long n = ftell(fp);
  fseek(fp, cur, SEEK_SET);
  return n < 0 ? 0 : static_cast<size_t>(n);
}

bool HalFile::seek(size_t pos) { return fp && fseek(fp, static_cast<long>(pos), SEEK_SET) == 0; }

bool HalFile::seekCur(int64_t offset) { return fp && fseek(fp, static_cast<long>(offset), SEEK_CUR) == 0; }

size_t HalFile::position() const { return fp ? static_cast<size_t>(ftell(fp)) : 0; }

int HalFile::read(void* buf, size_t count) {
  if (!fp) return -1;
  return static_cast<int>(fread(buf, 1, count, fp));
}

bool HalFile::close() {
  if (!fp) return true;
  const bool ok = fclose(fp) == 0;
  fp = nullptr;
  return ok;
}

bool HalStorage::ensureDirectoryExists(const char* path) {
  mkdirp(mapPath(path));
  return true;
}

bool HalStorage::exists(const char* path) {
  struct stat st {};
  return stat(mapPath(path).c_str(), &st) == 0;
}

String HalStorage::readFile(const char* path) {
  std::ifstream in(mapPath(path));
  std::ostringstream ss;
  ss << in.rdbuf();
  return String(ss.str());
}

bool HalStorage::writeFile(const char* path, const String& content) {
  const std::string full = mapPath(path);
  const auto slash = full.find_last_of('/');
  if (slash != std::string::npos) mkdirp(full.substr(0, slash));
  std::ofstream out(full);
  out << content.c_str();
  return static_cast<bool>(out);
}

bool HalStorage::openFileForRead(const char*, const char* path, HalFile& file) {
  FILE* fp = fopen(mapPath(path).c_str(), "rb");
  if (!fp) return false;
  file = HalFile(fp);
  return true;
}

bool HalStorage::openFileForRead(const char* moduleName, const std::string& path, HalFile& file) {
  return openFileForRead(moduleName, path.c_str(), file);
}

namespace FsHelpers {
namespace {
bool endsWith(std::string_view path, std::string_view ext) {
  if (path.size() < ext.size()) return false;
  for (size_t i = 0; i < ext.size(); ++i) {
    const char a = path[path.size() - ext.size() + i];
    const char b = ext[i];
    const char al = a >= 'A' && a <= 'Z' ? static_cast<char>(a - 'A' + 'a') : a;
    if (al != b) return false;
  }
  return true;
}
}  // namespace
bool hasTxtExtension(std::string_view path) { return endsWith(path, ".txt"); }
bool hasMarkdownExtension(std::string_view path) { return endsWith(path, ".md"); }
bool hasEpubExtension(std::string_view path) { return endsWith(path, ".epub"); }
}  // namespace FsHelpers
