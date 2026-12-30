#pragma once

class GfxRenderer;

namespace tempad {

// Load the SD Chinese font pack and attach it as a per-glyph fallback.
// Safe to call more than once. Returns true when at least one CJK face loaded.
bool loadCjkFallback(GfxRenderer& renderer);
bool ensureCjkFonts(GfxRenderer& renderer);
bool cjkPackReady();
const char* cjkMissingMessage();
void preferCjkFallback(GfxRenderer& renderer, const char* text);

}  // namespace tempad
