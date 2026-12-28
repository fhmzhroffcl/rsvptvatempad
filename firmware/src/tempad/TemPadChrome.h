#pragma once

class GfxRenderer;
class MappedInputManager;

namespace tempad {

constexpr int kTouchMin = 44;

int rowHeight(const MappedInputManager& input);
void drawHeader(GfxRenderer& renderer, const char* title, const char* right = nullptr);
void drawFooter(GfxRenderer& renderer, const char* hints);
void drawHairline(GfxRenderer& renderer, int y);
void drawInvertedRow(GfxRenderer& renderer, int y, int h, const char* label, bool selected);
bool hitRow(int touchX, int touchY, int top, int rowH, int count, int& row);

}  // namespace tempad
