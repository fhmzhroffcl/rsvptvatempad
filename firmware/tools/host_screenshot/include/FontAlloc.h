#pragma once
#include <cstdlib>
inline void* fiFontMalloc(size_t size) { return std::malloc(size); }
inline void fiFontFree(void* p) { std::free(p); }
inline void* fiFontRealloc(void* p, size_t size) { return std::realloc(p, size); }
