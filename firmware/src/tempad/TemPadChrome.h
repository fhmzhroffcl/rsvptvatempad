#pragma once

class GfxRenderer;
class MappedInputManager;

namespace tempad {

constexpr int kTouchMin = 44;
constexpr int kSimTop = 40;
constexpr int kSimStrip = 52;
constexpr int kSimBottom = 86;
constexpr int kSmallLine = 22;
constexpr int kUiLine = 26;

int rowHeight(const MappedInputManager& input);
void drawPaper(GfxRenderer& renderer);
void drawHeader(GfxRenderer& renderer, const char* title, const char* right = nullptr);
void drawFooter(GfxRenderer& renderer, const char* hints);
void drawHairline(GfxRenderer& renderer, int y);
void drawInvertedRow(GfxRenderer& renderer, int y, int h, const char* label, bool selected);
bool hitRow(int touchX, int touchY, int top, int rowH, int count, int& row);

void drawCircle(GfxRenderer& renderer, int cx, int cy, int r, bool black = true);
void drawGlobe(GfxRenderer& renderer, int cx, int cy, int r, int step, int seed);
void drawWrapped(GfxRenderer& renderer, int fontId, int x, int y, int maxWidth, int lineH, int maxLines, const char* text,
                 bool black = true);
void formatFieldDate(char* out, int outLen);

void drawSimFrame(GfxRenderer& renderer, int activeTab, int activeIcon);
void drawSimBottom(GfxRenderer& renderer, const char* left, const char* mid, const char* right, int lit);
void drawSimFooter(GfxRenderer& renderer, const char* coords);
void drawProgressScreen(GfxRenderer& renderer, const char* label, int progress);
void drawReaderHudMark(GfxRenderer& renderer);
void drawReaderListChrome(GfxRenderer& renderer, const char* title, const char* const* rows, int count, int selected,
                          const char* footer);

}  // namespace tempad
