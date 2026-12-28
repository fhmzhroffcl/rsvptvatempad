#include "TemPadTva.h"

#include "TemPadL10n.h"

namespace tempad {

const std::vector<Branch>& branches() {
  static const std::vector<Branch> kBranches = {
      {"e616", "EARTH-616  SACRED", "BUMI-616  SUCI", "EARTH-616", "PRIME SACRED LINE", "GARIS SUCI UTAMA", 12,
       "616.00.01", true},
      {"e838", "EARTH-838", "BUMI-838", "EARTH-838", "ILLUMINATI VARIANT", "VARIAN ILLUMINATI", 47, "838.14.22", false},
      {"b1949", "STEVE ROGERS 1949", "STEVE ROGERS 1949", "BRANCH-1949", "POST-WAR BRANCH", "CABANG PASCA PERANG", 63,
       "1949.07.04", false},
      {"lam1", "LAMENTIS-1", "LAMENTIS-1", "LAMENTIS-1", "MOON COLLISION", "PERLANGGARAN BULAN", 81, "LAM.01.77", false},
      {"void", "VOID AT END OF TIME", "KEHAMPAAN HUJUNG MASA", "VOID-EOT", "ALIOTH THRESHOLD", "AMBANG ALIOTH", 99,
       "END.00.00", false},
      {"e199999", "EARTH-199999", "BUMI-199999", "EARTH-199999", "NEW YORK 2012 BRANCH", "CABANG NEW YORK 2012", 38,
       "199999.12.05", false},
      {"tva", "TVA HEADQUARTERS", "IBU PEJABAT PVM", "TVA-HQ", "OUTSIDE TIME", "DI LUAR MASA", 4, "TVA.00.HQ", true},
  };
  return kBranches;
}

const std::vector<GuideEntry>& guidebook() {
  static const std::vector<GuideEntry> kEntries = {
      {"01  SACRED TIMELINE", "01  GARIS MASA SUCI",
       "The Sacred Timeline is the approved sequence of events. Every cleared page is pruned back into a single spine. Unread pages remain as thin branches until the cursor reaches them.",
       "Garis Masa Suci ialah urutan peristiwa yang diluluskan. Setiap muka yang selesai dipangkas menjadi satu tulang. Muka yang belum dibaca kekal sebagai cabang nipis sehingga kursor sampai."},
      {"02  NEXUS EVENTS", "02  PERISTIWA NEXUS",
       "A Nexus Event is a choice that can branch a universe off the Sacred Timeline. Analysts mark the variance, then decide whether the branch may stand or must be reset.",
       "Peristiwa Nexus ialah pilihan yang boleh mencabangkan alam daripada Garis Masa Suci. Penganalisis menanda variasi, kemudian memutuskan sama ada cabang boleh kekal atau mesti ditetapkan semula."},
      {"03  TEMPAD OPERATION", "03  OPERASI TEMPAD",
       "Select a universe on the TemPad monitor. Read Universe ID, Nexus Event, Variance Energy, and Coordinates. Use TIME DOOR to jump. Keep the device offline. The archive stays on local storage.",
       "Pilih alam pada monitor TemPad. Baca ID Alam, Peristiwa Nexus, Tenaga Variasi, dan Koordinat. Guna PINTU MASA untuk melompat. Pastikan peranti luar talian. Arkib kekal pada storan tempatan."},
      {"04  RESET CHARGES", "04  CAJ TETAPAN SEMULA",
       "A Reset Charge collapses a branched event and returns the line to its intended course. On this TemPad, a full invert flash clears e-ink ghosting.",
       "Caj Tetapan Semula meruntuhkan peristiwa bercabang dan mengembalikan garis kepada laluan yang dimaksudkan. Pada TemPad ini, kilat songsang penuh membersihkan bayang e-dakwat."},
      {"05  PRUNING PROTOCOL", "05  PROTOKOL PANGKASAN",
       "Prune only the active branch. Sacred lines hold. After a prune, the timeline cursor advances and the collapsed branch leaves the monitor.",
       "Pangkas hanya cabang aktif. Garis suci kekal. Selepas pangkasan, kursor garis masa mara dan cabang yang runtuh hilang dari monitor."},
      {"06  TIME LOOM", "06  ALAT TENUN MASA",
       "The Time Loom weaves remaining branches into a readable line. RSVP locks one focal letter so the eye stays still while the text advances.",
       "Alat Tenun Masa menenun baki cabang menjadi garis yang boleh dibaca. RSVP mengunci satu huruf fokus supaya mata kekal diam sementara teks mara."},
  };
  return kEntries;
}

const Branch& TvaSim::current() const {
  const auto& b = branches();
  int i = selected;
  if (i < 0) i = 0;
  if (i >= static_cast<int>(b.size())) i = static_cast<int>(b.size()) - 1;
  return b[static_cast<size_t>(i)];
}

bool TvaSim::isPruned(int index) const {
  if (index < 0 || index >= 8) return false;
  return pruned_[index];
}

int TvaSim::activeCount() const {
  int n = 0;
  for (size_t i = 0; i < branches().size(); ++i) {
    if (!pruned_[i]) n++;
  }
  return n;
}

void TvaSim::select(int index) {
  const int n = static_cast<int>(branches().size());
  if (n <= 0) return;
  if (index < 0) index = 0;
  if (index >= n) index = n - 1;
  selected = index;
  doorOpen = false;
}

bool TvaSim::pruneSelected() {
  const Branch& b = current();
  if (b.sacred) {
    lastEvent = t("SACRED TIMELINE HOLDS", "GARIS MASA SUCI KEKAL");
    return false;
  }
  if (pruned_[selected]) {
    lastEvent = t("PRUNED", "DIPANGKAS");
    return false;
  }
  pruned_[selected] = true;
  lastEvent = t("BRANCH PRUNED", "CABANG DIPANGKAS");
  doorOpen = false;
  return true;
}

void TvaSim::timeDoor() {
  const int n = static_cast<int>(branches().size());
  for (int step = 1; step <= n; ++step) {
    const int i = (selected + step) % n;
    if (!pruned_[i]) {
      selected = i;
      doorOpen = true;
      lastEvent = t("TIME DOOR OPEN", "PINTU MASA DIBUKA");
      return;
    }
  }
  lastEvent = t("SACRED TIMELINE HOLDS", "GARIS MASA SUCI KEKAL");
}

}  // namespace tempad
