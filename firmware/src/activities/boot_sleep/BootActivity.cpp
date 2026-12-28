#include "BootActivity.h"

#include <Arduino.h>
#include <GfxRenderer.h>
#include <HalDisplay.h>

#include "tempad/TemPadBrand.h"

void BootActivity::onEnter() {
  Activity::onEnter();
  // Stepped 1-bit boot: Direction A -> B -> C, then settle on the branching thread.
  for (int frame = 0; frame < 3; ++frame) {
    tempad::drawBootSplash(renderer, frame);
    renderer.displayBuffer(HalDisplay::FAST_REFRESH);
    delay(400);
  }
  tempad::drawBootSplash(renderer, 0);
  renderer.displayBuffer(HalDisplay::FAST_REFRESH);
}
