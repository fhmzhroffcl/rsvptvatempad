#pragma once
enum class Language { EN, ID };
class I18n {
 public:
  void setLanguage(Language) {}
};
inline I18n I18N;
