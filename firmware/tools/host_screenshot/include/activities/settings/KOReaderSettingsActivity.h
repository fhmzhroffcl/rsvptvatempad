#pragma once
#include "activities/Activity.h"
class KOReaderSettingsActivity : public Activity {
 public:
  KOReaderSettingsActivity(GfxRenderer& renderer, MappedInputManager& input)
      : Activity("KOReader", renderer, input) {}
};
