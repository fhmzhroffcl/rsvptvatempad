#pragma once

class MappedInputManager {
 public:
  enum class Button { Back, Confirm, Left, Right, Up, Down, Power, PageBack, PageForward };
  enum class SwipeDir { None, Left, Right, Up, Down };
  bool touch = false;
  bool hasTouch() const { return touch; }
  bool wasReleased(Button) const { return false; }
  bool wasPressed(Button) const { return false; }
  bool isPressed(Button) const { return false; }
  bool wasLongPressed(Button, unsigned long) const { return false; }
  bool wasScreenTapped(int&, int&) const { return false; }
  bool isScreenTouchHeld(int&, int&) const { return false; }
  bool wasScreenTouchReleased() const { return false; }
  SwipeDir wasSwipe() const { return SwipeDir::None; }
};
