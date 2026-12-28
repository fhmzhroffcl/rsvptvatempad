#pragma once

class GfxRenderer;

namespace tempad {

// Draw one of the three 1-bit logo directions into a square box.
// direction: 0 branching thread, 1 time loop, 2 word stream.
void drawLogo(GfxRenderer& renderer, int x, int y, int size, int direction, bool black = true);
void drawBootSplash(GfxRenderer& renderer, int direction);
void drawSleepScreen(GfxRenderer& renderer);

}  // namespace tempad
