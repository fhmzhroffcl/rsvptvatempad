#pragma once

#include <memory>

#include "activities/Activity.h"

class ActivityManager {
 public:
  void replaceActivity(std::unique_ptr<Activity>&&) {}
  void pushActivity(std::unique_ptr<Activity>&&) {}
  void goToLibrary() {}
  void goToFileBrowser() {}
  void goToFileTransfer() {}
  void goToSettings() {}
  void requestUpdate(bool = false) {}
};

inline ActivityManager activityManager;
