#pragma once
#include <cstdint>
#include <cstdio>
#include <string>

class String {
  std::string s;

 public:
  String() = default;
  String(const char* c) : s(c ? c : "") {}
  String(const std::string& v) : s(v) {}
  const char* c_str() const { return s.c_str(); }
  size_t length() const { return s.size(); }
  String& operator+=(const String& o) {
    s += o.s;
    return *this;
  }
  String& operator+=(const char* o) {
    s += o ? o : "";
    return *this;
  }
};

inline String operator+(String a, const char* b) {
  a += b;
  return a;
}
inline String operator+(String a, const String& b) {
  a += b.c_str();
  return a;
}

inline unsigned long millis() { return 0; }
struct HostEsp {
  size_t getFreeHeap() const { return 8 * 1024 * 1024; }
  size_t getMaxAllocHeap() const { return 8 * 1024 * 1024; }
};
inline HostEsp ESP;
inline void delay(unsigned long) {}
