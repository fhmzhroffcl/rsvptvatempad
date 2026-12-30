#pragma once

class GfxRenderer;
class Epub;

namespace tempad {

bool loadCjkFallback(GfxRenderer& renderer);
bool ensureCjkFonts(GfxRenderer& renderer);
bool ensureUiCjkFallback(GfxRenderer& renderer, int primaryFontId, const char* text);
bool cjkPackReady();
const char* cjkMissingMessage();
void preferCjkFallback(GfxRenderer& renderer, const char* text);
bool bookLooksChinese(Epub& epub);
void prepareChineseBook(GfxRenderer& renderer, Epub& epub);
void releaseChineseBook(GfxRenderer& renderer);
bool chineseBookActive();

}  // namespace tempad
