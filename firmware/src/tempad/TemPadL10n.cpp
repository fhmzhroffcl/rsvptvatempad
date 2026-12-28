#include "TemPadL10n.h"

namespace tempad {
namespace {
Lang gLang = Lang::En;
}

void setLang(Lang value) { gLang = value == Lang::Bm ? Lang::Bm : Lang::En; }
Lang lang() { return gLang; }
bool isBm() { return gLang == Lang::Bm; }
void toggleLang() { gLang = isBm() ? Lang::En : Lang::Bm; }
const char* t(const char* en, const char* bm) { return isBm() ? bm : en; }
const char* org() { return t("TVA", "PVM"); }
const char* orgFull() { return t("TIME VARIANCE AUTHORITY", "PENGUATKUASA VARIASI MASA"); }
const char* builtBy() { return t("Built by wartaai.com", "Dibina oleh wartaai.com"); }

}  // namespace tempad
