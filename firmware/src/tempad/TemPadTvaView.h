#pragma once

class GfxRenderer;

namespace tempad {

class TvaSim;

void drawTvaSim(GfxRenderer& renderer, const TvaSim& sim, bool alertLit);

}  // namespace tempad
