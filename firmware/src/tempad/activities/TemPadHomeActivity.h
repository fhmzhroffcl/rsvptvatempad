#pragma once

#include "activities/Activity.h"
#include "util/ButtonNavigator.h"

class TemPadHomeActivity final : public Activity {
  ButtonNavigator buttonNavigator;
  int selected = 0;
  static constexpr int kCount = 16;

 public:
  explicit TemPadHomeActivity(GfxRenderer& renderer, MappedInputManager& mappedInput)
      : Activity("TemPadHome", renderer, mappedInput) {}
  void onEnter() override;
  void loop() override;
  void render(RenderLock&&) override;
  bool isHomeActivity() const override { return true; }

 private:
  const char* label(int index) const;
  void activate(int index);
  int visibleTop() const;
};
