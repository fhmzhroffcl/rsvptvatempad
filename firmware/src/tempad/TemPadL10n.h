#pragma once

namespace tempad {

enum class Lang : unsigned char { En = 0, Bm = 1 };

void setLang(Lang lang);
Lang lang();
bool isBm();
void toggleLang();
const char* t(const char* en, const char* bm);

const char* org();
const char* orgFull();
const char* builtBy();

}  // namespace tempad
