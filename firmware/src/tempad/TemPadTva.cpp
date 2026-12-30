#include "TemPadTva.h"

#include <cstdio>
#include <cstring>

#include "TemPadL10n.h"

namespace tempad {
namespace {

// 52 sourced realities from Android TemPad 5.2.2. Citations: docs/earths.md.
const EarthRecord kEarths[kEarthCount] = {
    {"e616", "EARTH-616", "SACRED TIMELINE", "GARIS MASA SUCI", "MCU; named on screen in Multiverse of Madness", "MCU; dinamakan dalam Multiverse of Madness", EarthStatus::Destroyed, "Main MCU reality. Doomsday ends when Earth-616 and Earth-828 collide and Battleworld forms", "Realiti utama MCU. Doomsday berakhir apabila Earth-616 dan Earth-828 berlanggar dan Battle", true, 616},
    {"e199999", "EARTH-199999", "MCU HANDBOOK ALIAS", "ALIAS BUKU PANDUAN MCU", "Marvel Comics Official Handbook; same reality as", "Buku Panduan Marvel Comics; realiti sama dengan ", EarthStatus::Destroyed, "Older handbook number for the MCU. Not a separate Fantastic Four world. Lost with Earth-61", "Nombor buku panduan lama untuk MCU. Bukan dunia Fantastic Four. Hilang bersama Earth-616.", true, 199},
    {"e838", "EARTH-838", "ILLUMINATI EARTH", "BUMI ILLUMINATI", "Doctor Strange in the Multiverse of Madness", "Doctor Strange in the Multiverse of Madness", EarthStatus::Destroyed, "Illuminati reality. Their Strange caused an incursion. MCU Wiki status: Destroyed, cited t", "Realiti Illuminati. Strange mereka menyebabkan inkursi. Status wiki MCU: Dimusnahkan. Buka", false, 838},
    {"e828", "EARTH-828", "FIRST STEPS EARTH", "BUMI FIRST STEPS", "The Fantastic Four: First Steps; Avengers: Dooms", "The Fantastic Four: First Steps; Avengers: Dooms", EarthStatus::Destroyed, "Fantastic Four and Doctor Doom's Earth. Last collision is with Earth-616. MCU Wiki status:", "Bumi Fantastic Four dan Doctor Doom. Perlanggaran terakhir dengan Earth-616. Status wiki M", false, 828},
    {"e10005", "EARTH-10005", "X-MEN EARTH", "BUMI X-MEN", "Fox X-Men; Deadpool & Wolverine; Avengers: Dooms", "Filem X-Men Fox; Deadpool & Wolverine; Avengers:", EarthStatus::Destroyed, "Wars with Earth-1127, survives by destroying it, then Doom turns the Earth-10005 cannon on", "Berperang dengan Earth-1127, terselamat dengan memusnahkannya, kemudian Doom memusingkan m", false, 10005},
    {"e1127", "EARTH-1127", "DOOMSDAY SPIDER-MAN", "SPIDER-MAN DOOMSDAY", "Avengers: Doomsday; MCU Wiki separates this from", "Avengers: Doomsday; wiki MCU membezakan ini dari", EarthStatus::Destroyed, "Spider-Man universe that wars with Earth-10005. Magneto detonates the antimatter bomb and ", "Alam Spider-Man yang berperang dengan Earth-10005. Magneto meledakkan bom antijirim dan me", false, 1127},
    {"e1438", "EARTH-1438", "STARK SOLUTIONS", "STARK SOLUTIONS", "Avengers: Doomsday", "Avengers: Doomsday", EarthStatus::Destroyed, "Tony Stark's Earth, destroyed in an incursion. A Stark Solutions craft escapes and later l", "Bumi Tony Stark, dimusnahkan dalam inkursi. Kapal Stark Solutions terlepas dan kemudian me", false, 1438},
    {"e96283", "EARTH-96283", "RAIMI SPIDER-MAN", "SPIDER-MAN RAIMI", "Spider-Man: No Way Home; MCU Wiki number, marked", "Spider-Man: No Way Home; nombor wiki MCU, ditand", EarthStatus::Destroyed, "Organic-webbing Spider-Man universe. Number is a wiki designation, not spoken in No Way Ho", "Alam Spider-Man sarang organik. Nombor ialah penamaan wiki. Doomsday menyatakan hanya tiga", false, 96283},
    {"e120703", "EARTH-120703", "WEBB SPIDER-MAN", "SPIDER-MAN WEBB", "Spider-Man: No Way Home; MCU Wiki number, marked", "Spider-Man: No Way Home; nombor wiki MCU, ditand", EarthStatus::Destroyed, "Amazing Spider-Man continuity pulled into No Way Home. Doomsday collapse leaves three univ", "Kesinambungan Amazing Spider-Man ditarik ke No Way Home. Keruntuhan Doomsday meninggalkan ", false, 120703},
    {"e688", "EARTH-688", "VENOM EARTH", "BUMI VENOM", "Venom films; MCU Wiki number", "Filem Venom; nombor wiki MCU", EarthStatus::Destroyed, "Eddie Brock and Venom. Wiki places this universe beside the No Way Home crossings.", "Eddie Brock dan Venom. Wiki meletakkan alam ini di sisi lintasan No Way Home.", false, 688},
    {"e121698", "EARTH-121698", "2005 FANTASTIC FOUR", "FANTASTIC FOUR 2005", "2005 Fantastic Four films; Deadpool & Wolverine", "Filem Fantastic Four 2005; Deadpool & Wolverine", EarthStatus::Destroyed, "Fantastic Four formed in 2004. Members are pruned to the Void. Not Earth-828 and not Earth", "Fantastic Four terbentuk pada 2004. Ahli dipangkas ke Void. Bukan Earth-828 dan bukan Eart", false, 121698},
    {"e617", "EARTH-617", "DEFENDER STRANGE", "DEFENDER STRANGE", "Multiverse of Madness; number from director comm", "Multiverse of Madness; nombor daripada ulasan pe", EarthStatus::Destroyed, "Defender Strange helps America Chavez, then dies. Wikipedia lists Earth-617 from Sam Raimi", "Defender Strange membantu America Chavez, kemudian mati. Wikipedia menyenaraikan Earth-617", false, 617},
    {"utopia", "UNNUMBERED, UTOPIAN PARALLEL", "AMERICA CHAVEZ HOME", "RUMAH AMERICA CHAVEZ", "Doctor Strange in the Multiverse of Madness", "Doctor Strange in the Multiverse of Madness", EarthStatus::Destroyed, "Unnumbered. America Chavez and her mothers' home. No Earth number is given on screen.", "Tidak bernombor. Rumah America Chavez dan ibunya. Tiada nombor Bumi di skrin.", false, 42},
    {"darkhold", "UNNUMBERED, DARKHOLD INCURSION", "SINISTER STRANGE EARTH", "BUMI SINISTER STRANGE", "Doctor Strange in the Multiverse of Madness", "Doctor Strange in the Multiverse of Madness", EarthStatus::Destroyed, "Unnumbered. A Strange who dreamwalked with the Darkhold. His reality is a ruined incursion", "Tidak bernombor. Strange yang dreamwalk dengan Darkhold. Realitinya musnah akibat inkursi.", false, 66},
    {"paint", "UNNUMBERED, PAINT WORLD", "PAINT UNIVERSE", "ALAM CAT", "Doctor Strange in the Multiverse of Madness tran", "Transit Multiverse of Madness", EarthStatus::Destroyed, "Unnumbered. Strange and America fall through a universe whose terrain is liquid paint.", "Tidak bernombor. Strange dan America jatuh melalui alam yang rupabuminya cat cecair.", false, 17},
    {"comicworld", "UNNUMBERED, COMIC BOOK WORLD", "ANIMATED PAGE WORLD", "ALAM HALAMAN KOMIK", "Doctor Strange in the Multiverse of Madness tran", "Transit Multiverse of Madness", EarthStatus::Destroyed, "Unnumbered. A two-dimensional world drawn like comic pages, crossed during the multiverse ", "Tidak bernombor. Alam dua dimensi seperti halaman komik.", false, 18},
    {"e1130", "EARTH-1130", "2012 TIME HEIST", "ROMPAKAN MASA 2012", "Avengers: Endgame; Loki", "Avengers: Endgame; Loki", EarthStatus::Pruned, "New York 2012 branch from the Time Heist. Loki's escape with the Tesseract is the nexus th", "Cabang New York 2012 daripada Rompakan Masa. Pelarian Loki dengan Tesseract ialah nexus ya", false, 1130},
    {"heist2014", "UNNUMBERED, 2014 HEIST BRANCH", "MORAG AND VORMIR BRANCH", "CABANG MORAG DAN VORMIR", "Avengers: Endgame", "Avengers: Endgame", EarthStatus::Pruned, "Unnumbered. 2014 branch where the Avengers take the Power and Soul Stones, and a 2014 Than", "Tidak bernombor. Cabang 2014 apabila Avengers mengambil Batu Kuasa dan Jiwa.", false, 2014},
    {"stevebranch", "UNNUMBERED, ENDGAME BRANCH", "STEVE AND PEGGY BRANCH", "CABANG STEVE DAN PEGGY", "Avengers: Endgame; Avengers: Doomsday", "Avengers: Endgame; Avengers: Doomsday", EarthStatus::Pruned, "Unnumbered. Steve stays with Peggy. Doomsday says a Loki later moves Steve and Peggy to Ea", "Tidak bernombor. Steve tinggal bersama Peggy. Doomsday menyatakan Loki kemudian memindahka", false, 1949},
    {"e62171", "EARTH-62171", "SYLVIE BRANCH", "CABANG SYLVIE", "Loki season 1", "Loki musim 1", EarthStatus::Pruned, "Sylvie's branched reality. The TVA hunts her as a variant. She later kills He Who Remains.", "Realiti bercabang Sylvie. PVM memburunya sebagai varian. Dia kemudian membunuh He Who Rema", false, 62171},
    {"e1247", "EARTH-1247", "CYCLIST LOKI", "LOKI BERBASIKAL", "Loki 1.02, The Variant", "Loki 1.02, The Variant", EarthStatus::Pruned, "Loki variant L1247, pruned by the TVA. One of the numbered Lokis shown in the Void setup.", "Varian Loki L1247, dipangkas oleh PVM.", false, 1247},
    {"void", "UNNUMBERED, THE VOID", "TVA VOID", "VOID PVM", "Loki season 1; Deadpool & Wolverine", "Loki musim 1; Deadpool & Wolverine", EarthStatus::Pruned, "Unnumbered. End-of-time dumping ground for pruned people and objects. Alioth consumes what", "Tidak bernombor. Tempat buangan hujung masa untuk orang dan objek yang dipangkas. Alioth m", false, 0},
    {"citadel", "UNNUMBERED, CITADEL", "END OF TIME CITADEL", "KOTA HUJUNG MASA", "Loki season 1 finale; Loki season 2 finale", "Final musim 1 Loki; final musim 2 Loki", EarthStatus::Destroyed, "Unnumbered. He Who Remains rules here until Sylvie kills him. In season 2 the Citadel lies", "Tidak bernombor. He Who Remains memerintah di sini sehingga Sylvie membunuhnya. Dalam musi", false, 31},
    {"loom", "UNNUMBERED, TEMPORAL LOOM", "LOOM AND YGGDRASIL", "ALAT TENUN DAN YGGDRASIL", "Loki season 2; Avengers: Doomsday", "Loki musim 2; Avengers: Doomsday", EarthStatus::Destroyed, "Unnumbered. The Loom weaves raw time. It fails under the branches. Loki becomes the tree h", "Tidak bernombor. Alat Tenun menenun masa. Loki menjadi pokok yang memegang garis masa. Doo", false, 32},
    {"e3311987", "EARTH-3311987", "SYLVIE 1982 BRANCH", "CABANG SYLVIE 1982", "Loki season 2", "Loki musim 2", EarthStatus::Destroyed, "Branched 1982. Sylvie arrives through He Who Remains' TemPad and lives quietly until the T", "Cabang 1982. Sylvie tiba melalui TemPad He Who Remains dan hidup biasa.", false, 3311987},
    {"mobiuslife", "UNNUMBERED, LOKI S2 BRANCH", "DON'S REAL LIFE", "HIDUP SEBENAR DON", "Loki 2.05, Science/Fiction", "Loki 2.05, Science/Fiction", EarthStatus::Destroyed, "Unnumbered. When the Loom fails, Mobius is dropped into his life on Earth as Don.", "Tidak bernombor. Apabila Alat Tenun gagal, Mobius jatuh ke hidupnya di Bumi sebagai Don.", false, 205},
    {"oblife", "UNNUMBERED, LOKI S2 BRANCH", "OUROBOROS LIFE", "HIDUP OUROBOROS", "Loki 2.05 and 2.06", "Loki 2.05 dan 2.06", EarthStatus::Destroyed, "Unnumbered. Ouroboros is placed in his life on Earth as A.D. Doug when the Loom fails.", "Tidak bernombor. Ouroboros diletakkan dalam hidupnya di Bumi sebagai A.D. Doug.", false, 206},
    {"noor", "UNNUMBERED, NOOR DIMENSION", "CLANDESTINE HOME", "RUMAH CLANDESTINE", "Ms. Marvel", "Ms. Marvel", EarthStatus::Active, "Unnumbered dimension, not a numbered Earth. The Clandestines were exiled from Noor. Kamala", "Dimensi tidak bernombor, bukan Bumi bernombor. Clandestine dibuang dari Noor. Kamala Khan ", false, 7},
    {"marvels", "UNNUMBERED, MARVELS RIFT", "BINARY AND BEAST EARTH", "BUMI BINARY DAN BEAST", "The Marvels", "The Marvels", EarthStatus::Destroyed, "Unnumbered. Monica Rambeau is stranded in a reality where Maria Rambeau is Binary and Hank", "Tidak bernombor. Monica Rambeau terperangkap di realiti Binary dan Beast.", false, 181},
    {"oldlogan", "UNNUMBERED, OLD MAN LOGAN", "OLD MAN LOGAN REALITY", "REALITI OLD MAN LOGAN", "Deadpool & Wolverine", "Deadpool & Wolverine", EarthStatus::Destroyed, "Unnumbered. One of the Wolverine realities Deadpool visits while the TVA hunts a replaceme", "Tidak bernombor. Salah satu realiti Wolverine yang dilawati Deadpool.", false, 88},
    {"e701306", "EARTH-701306", "ELEKTRA EARTH", "BUMI ELEKTRA", "Daredevil and Elektra films; Deadpool & Wolverin", "Filem Daredevil dan Elektra; Deadpool & Wolverin", EarthStatus::Pruned, "Elektra's reality. She is pruned and sent to the Void, then recruited for the Void resista", "Realiti Elektra. Dia dipangkas dan dihantar ke Void.", false, 701306},
    {"e26320", "EARTH-26320", "BLADE EARTH", "BUMI BLADE", "Blade films; Deadpool & Wolverine", "Filem Blade; Deadpool & Wolverine", EarthStatus::Pruned, "Blade's reality. He is pruned to the Void and fights with the resistance.", "Realiti Blade. Dia dipangkas ke Void.", false, 26320},
    {"e66345", "EARTH-66345", "KID DEADPOOL", "DEADPOOL KANAK-KANAK", "Deadpool & Wolverine", "Deadpool & Wolverine", EarthStatus::Destroyed, "Numbered Deadpool variant reality. Most Deadpool Corps worlds on the wiki list have no num", "Realiti varian Deadpool yang bernombor.", false, 66345},
    {"e82111", "EARTH-82111", "CAPTAIN CARTER", "KAPTEN CARTER", "What If...?", "What If...?", EarthStatus::Destroyed, "Peggy Carter takes the serum. A Captain Carter also sits on the Earth-838 Illuminati; that", "Peggy Carter mengambil serum. Kapten Carter Illuminati Earth-838 ialah Carter yang berbeza", false, 82111},
    {"e21818", "EARTH-21818", "STAR-LORD T'CHALLA", "STAR-LORD T'CHALLA", "What If...?", "What If...?", EarthStatus::Destroyed, "T'Challa is taken by the Ravagers instead of Peter Quill.", "T'Challa dibawa Ravagers, bukan Peter Quill.", false, 21818},
    {"e89521", "EARTH-89521", "ZOMBIE OUTBREAK", "WABAK ZOMBI", "What If...?; Marvel Zombies", "What If...?; Marvel Zombies", EarthStatus::Destroyed, "Quantum Realm infection spreads across this Earth.", "Jangkitan Alam Kuantum merebak di Bumi ini.", false, 89521},
    {"e51825", "EARTH-51825", "AVENGERS ASSASSINATED", "AVENGERS DIBUNUH", "What If...? 1.03", "What If...? 1.03", EarthStatus::Destroyed, "Hank Pym kills the Avengers candidates after Hope van Dyne dies on a S.H.I.E.L.D. mission.", "Hank Pym membunuh calon Avengers selepas Hope van Dyne mati.", false, 51825},
    {"e91233", "EARTH-91233", "CORRUPTED STRANGE", "STRANGE TERASUK", "What If...? 1.04", "What If...? 1.04", EarthStatus::Destroyed, "Christine dies. Strange Supreme breaks his universe trying to undo her death. The Watcher ", "Christine mati. Strange Supreme merosakkan alamnya.", false, 91233},
    {"e29929", "EARTH-29929", "ULTRON WON", "ULTRON MENANG", "What If...? 1.08", "What If...? 1.08", EarthStatus::Destroyed, "Ultron takes the Mind Stone and destroys Earth. He later fights the Watcher across the mul", "Ultron mengambil Batu Minda dan memusnahkan Bumi.", false, 29929},
    {"e32938", "EARTH-32938", "KILLMONGER'S WAR", "PERANG KILLMONGER", "What If...? 1.06", "What If...? 1.06", EarthStatus::Destroyed, "Killmonger saves Tony Stark and uses that debt to start a war.", "Killmonger menyelamatkan Tony Stark dan menggunakan hutang itu untuk memulakan perang.", false, 32938},
    {"e72124", "EARTH-72124", "PARTY PRINCE THOR", "THOR PUTERA PESTA", "What If...? 1.07", "What If...? 1.07", EarthStatus::Destroyed, "Odin returns Loki to the Frost Giants. Thor grows up a party prince.", "Odin mengembalikan Loki kepada Gergasi Fros. Thor membesar sebagai putera pesta.", false, 72124},
    {"e625", "EARTH-625", "NOVA CORPS NEBULA", "NEBULA NOVA CORPS", "What If...? season 2", "What If...? musim 2", EarthStatus::Destroyed, "Nebula joins the Nova Corps and defends Xandar.", "Nebula menyertai Nova Corps dan mempertahankan Xandar.", false, 625},
    {"e43166", "EARTH-43166", "KAHHORI", "KAHHORI", "What If...? 2.06", "What If...? 2.06", EarthStatus::Destroyed, "The Tesseract falls in the Haudenosaunee Confederacy. Kahhori gains its power.", "Tesseract jatuh di Konfederasi Haudenosaunee. Kahhori mendapat kuasanya.", false, 43166},
    {"battleworld", "UNNUMBERED, BATTLEWORLD", "MCU BATTLEWORLD", "BATTLEWORLD MCU", "Avengers: Doomsday ending", "Pengakhiran Avengers: Doomsday", EarthStatus::Active, "Unnumbered in the MCU. Doom builds it from the collision of Earth-616 and Earth-828 and ru", "Tidak bernombor dalam MCU. Doom membinanya daripada perlanggaran Earth-616 dan Earth-828.", false, 2026},
    {"e-trn414", "EARTH-TRN414", "REVISED X-MEN CUT", "POTONGAN X-MEN DISEMAK", "Marvel Database temporary number", "Nombor sementara Marvel Database", EarthStatus::Destroyed, "Database label for the post-Days of Future Past films. On screen, Deadpool & Wolverine cal", "Label pangkalan data untuk filem selepas Days of Future Past. Di skrin, francais itu Earth", false, 414},
    {"c616", "EARTH-616", "COMICS PRIME EARTH", "BUMI PERDANA KOMIK", "Marvel Comics; Daredevils #7 named the number", "Marvel Comics; Daredevils #7 menamakan nombor", EarthStatus::Active, "Comics prime reality, separate from the MCU file. Secret Wars #1 ends as Earth-616 and Ear", "Realiti perdana komik, berasingan daripada fail MCU. Secret Wars #1 berakhir apabila Earth", false, 6160},
    {"c1610", "EARTH-1610", "ULTIMATE UNIVERSE", "ALAM ULTIMATE", "Ultimate Spider-Man #1; Secret Wars (2015)", "Ultimate Spider-Man #1; Secret Wars (2015)", EarthStatus::Destroyed, "Ultimate Marvel. Final Time Runs Out incursion is Earth-1610 against Earth-616. Both Earth", "Ultimate Marvel. Inkursi terakhir Earth-1610 lawan Earth-616. Kedua-dua Bumi dimusnahkan.", false, 1610},
    {"c65", "EARTH-65", "SPIDER-GWEN EARTH", "BUMI SPIDER-GWEN", "Edge of Spider-Verse #2", "Edge of Spider-Verse #2", EarthStatus::Active, "Gwen Stacy is bitten instead of Peter Parker. Marvel Database status: Existing.", "Gwen Stacy digigit, bukan Peter Parker. Status Marvel Database: Existing.", false, 65},
    {"c928", "EARTH-928", "MARVEL 2099", "MARVEL 2099", "Spider-Man 2099 #1", "Spider-Man 2099 #1", EarthStatus::Destroyed, "Future 2099 reality of Miguel O'Hara. Marvel Database status: Destroyed.", "Realiti masa depan 2099 Miguel O'Hara. Status Marvel Database: Dimusnahkan.", false, 928},
    {"c311", "EARTH-311", "MARVEL 1602", "MARVEL 1602", "Marvel 1602 #1", "Marvel 1602 #1", EarthStatus::Active, "Heroes awaken in 1602. Marvel Database status: Existing.", "Wira bangkit pada 1602. Status Marvel Database: Existing.", false, 311},
    {"c15513", "EARTH-15513", "COMICS BATTLEWORLD", "BATTLEWORLD KOMIK", "Secret Wars (2015) #2", "Secret Wars (2015) #2", EarthStatus::Destroyed, "Doom's patchwork planet after the multiverse dies. Marvel Database names the reality Earth", "Planet tampalan Doom selepas multiverse mati. Realiti dinamakan Earth-15513.", false, 15513},
    {"c4290001", "EARTH-4290001", "GREAT SOCIETY EARTH", "BUMI GREAT SOCIETY", "New Avengers (Vol. 3) #16-19; Time Runs Out", "New Avengers (Vol. 3); Time Runs Out", EarthStatus::Destroyed, "Great Society refuses to destroy another Earth to stop an incursion. The Illuminati destro", "Great Society enggan memusnahkan Bumi lain. Illuminati memusnahkan Earth-4290001 untuk men", false, 4290001},
};

const GuideEntry kGuide[kGuideCount] = {
    {"01  SOURCE NOTE  FIRST EDITION", "01  NOTA SUMBER  EDISI PERTAMA",
     "SOURCE NOTE. The Time Variance Authority Official Handbook, also called the TVA Guidebook, was written by Ouroboros, head of Repairs and Advancement. A copy sat on every TVA desk. MCU Wiki, Loki 2.01. No complete chapter list of the printed book has been published.",
     "NOTA SUMBER. Buku Panduan Rasmi Penguatkuasa Variasi Masa, juga dipanggil Buku Panduan PVM, ditulis oleh Ouroboros, ketua Pembaikan dan Kemajuan. Satu naskhah ada di setiap meja PVM. Wiki MCU, Loki 2.01. Tiada senarai bab lengkap buku bercetak yang diterbitkan."},
    {"02  SOURCE NOTE  QUOTED LINE", "02  NOTA SUMBER  BARIS DIPETIK",
     "SOURCE NOTE. Short quotation, Loki 2.01, as transcribed by the MCU Wiki. Ouroboros to Loki: \"There's one on every desk of the TVA. It's a detailed index of every mechanical classification and maintenance routine, in each sector, on every device, and inside every computer program at the TVA.\"",
     "NOTA SUMBER. Petikan pendek, Loki 2.01, seperti ditranskripsi Wiki MCU. Ouroboros kepada Loki: buku itu ada di setiap meja, dan ia indeks terperinci bagi setiap klasifikasi mekanikal dan rutin penyelenggaraan, pada setiap peranti dan di dalam setiap program komputer di PVM."},
    {"03  SOURCE NOTE  TEMPORAL LOOM", "03  NOTA SUMBER  ALAT TENUN TEMPORAL",
     "SOURCE NOTE. The handbook includes the inner workings of TVA devices, including instructions for the Temporal Loom. Ouroboros gave Loki a copy when the Loom was overloaded by branching timelines, and said he had written it. MCU Wiki handbook page, Loki 2.01.",
     "NOTA SUMBER. Buku panduan merangkumi cara kerja peranti PVM, termasuk arahan Alat Tenun Temporal. Ouroboros memberi Loki satu naskhah apabila Alat Tenun dibebani garis masa bercabang, dan berkata dia yang menulisnya. Halaman buku panduan Wiki MCU, Loki 2.01."},
    {"04  SOURCE NOTE  CASEY", "04  NOTA SUMBER  CASEY",
     "SOURCE NOTE. After the Sacred Timeline was allowed to branch, Casey carried a copy of the TVA Guidebook. MCU Wiki handbook page.",
     "NOTA SUMBER. Selepas Garis Masa Suci dibenarkan bercabang, Casey membawa satu naskhah Buku Panduan PVM. Halaman buku panduan Wiki MCU."},
    {"05  SOURCE NOTE  CHICAGO", "05  NOTA SUMBER  CHICAGO",
     "SOURCE NOTE. In the 1860s, Ravonna Renslayer left a handbook for young Victor Timely in Chicago, following He Who Remains' plan. Timely built prototype devices from it, including a prototype Temporal Loom shown at the 1893 exposition. MCU Wiki, Loki 2.03. TVA Archive dates the drop to Chicago, 1868.",
     "NOTA SUMBER. Pada 1860-an, Ravonna Renslayer meninggalkan buku panduan untuk Victor Timely muda di Chicago, mengikut rancangan He Who Remains. Timely membina prototaip daripadanya, termasuk prototaip Alat Tenun Temporal di ekspo 1893. Wiki MCU, Loki 2.03. Arkib PVM mentarikhkan penghantaran itu ke Chicago, 1868."},
    {"06  SOURCE NOTE  THE LOOP", "06  NOTA SUMBER  GELUNG",
     "SOURCE NOTE. Timely later meets Ouroboros and is glad to meet the author. Ouroboros says he learned what he knows from Timely. The handbook is the root of that loop: the book shapes Timely, and Timely shapes Ouroboros. TVA Archive handbook file, Loki 2.04.",
     "NOTA SUMBER. Timely kemudian bertemu Ouroboros dan gembira bertemu penulisnya. Ouroboros berkata dia belajar daripada Timely. Buku panduan ialah punca gelung itu: buku membentuk Timely, dan Timely membentuk Ouroboros. Fail buku panduan Arkib PVM, Loki 2.04."},
    {"07  SOURCE NOTE  A.D. DOUG", "07  NOTA SUMBER  A.D. DOUG",
     "SOURCE NOTE. After the Temporal Loom is destroyed, Loki still has a copy. He gives the guidebook to A.D. Doug, the branched version of Ouroboros, so Doug can build a TemPad. MCU Wiki, Loki 2.05. TVA Archive says Doug builds a working TemPad over 19 months in Pasadena, 1994.",
     "NOTA SUMBER. Selepas Alat Tenun Temporal musnah, Loki masih ada satu naskhah. Dia memberi buku panduan kepada A.D. Doug, versi bercabang Ouroboros, supaya Doug dapat membina TemPad. Wiki MCU, Loki 2.05. Arkib PVM menyatakan Doug membina TemPad yang berfungsi dalam 19 bulan di Pasadena, 1994."},
    {"08  SOURCE NOTE  SECOND EDITION", "08  NOTA SUMBER  EDISI KEDUA",
     "SOURCE NOTE. After the multiverse is freed, the reformed TVA publishes a new edition credited to Ouroboros and Victor Timely. MCU Wiki, Loki 2.06. The wiki marks the second-edition section as needing expansion. No full second-edition text was found.",
     "NOTA SUMBER. Selepas multiverse dibebaskan, PVM yang dibentuk semula menerbitkan edisi baharu yang dikreditkan kepada Ouroboros dan Victor Timely. Wiki MCU, Loki 2.06. Wiki menanda bahagian edisi kedua sebagai perlu dikembangkan. Tiada teks penuh edisi kedua ditemui."},
    {"09  FIELD NOTE  THIS TEMPAD", "09  NOTA LAPANGAN  TEMPAD INI",
     "FIELD NOTE. Original note for this reader, not a handbook passage. Open an Earth on the monitor, read its designation and nexus line, prune a branch that is not sacred, and use TIME DOOR for the branching Sacred Timeline. BOOKMARKS in the reader stores more than one place in a book.",
     "NOTA LAPANGAN. Nota asal untuk pembaca ini, bukan petikan buku panduan. Buka satu Bumi pada monitor, baca penamaan dan baris nexus, pangkas cabang yang tidak suci, dan guna PINTU MASA untuk Garis Masa Suci yang bercabang. PENANDA dalam pembaca menyimpan lebih daripada satu tempat dalam buku."},
};

int clampIndex(int index) {
  if (index < 0) return 0;
  if (index >= kEarthCount) return kEarthCount - 1;
  return index;
}

}  // namespace

const EarthRecord& earthAt(int index) { return kEarths[clampIndex(index)]; }

bool earthIsComics(const EarthRecord& earth) {
  return earth.id && earth.id[0] == 'c' && earth.id[1] >= '0' && earth.id[1] <= '9';
}

bool earthLostCatalog(const EarthRecord& earth) {
  return earth.catalogStatus == EarthStatus::Pruned || earth.catalogStatus == EarthStatus::Destroyed;
}

const GuideEntry& guideAt(int index) {
  if (index < 0) index = 0;
  if (index >= kGuideCount) index = kGuideCount - 1;
  return kGuide[index];
}

const char* earthName(const EarthRecord& earth) { return isBm() ? earth.nameBm : earth.nameEn; }
const char* earthSource(const EarthRecord& earth) { return isBm() ? earth.sourceBm : earth.sourceEn; }
const char* earthNexus(const EarthRecord& earth) { return isBm() ? earth.nexusBm : earth.nexusEn; }

const char* statusLabel(EarthStatus status) {
  switch (status) {
    case EarthStatus::Sacred:
      return t("SACRED", "SUCI");
    case EarthStatus::Pruned:
      return t("PRUNED", "DIPANGKAS");
    case EarthStatus::Incursion:
      return t("INCURSION", "INKURSI");
    case EarthStatus::Destroyed:
      return t("DESTROYED", "DIMUSNAHKAN");
    case EarthStatus::Active:
    default:
      return t("ACTIVE", "AKTIF");
  }
}

void earthCoordinates(const EarthRecord& earth, char* out, int outLen) {
  const int a = earth.globeSeed % 90;
  const int b = (earth.globeSeed / 7) % 180;
  std::snprintf(out, static_cast<size_t>(outLen), "%02d.%02dN  %03d.%02dW", a, earth.globeSeed % 60, b,
                (earth.globeSeed / 3) % 60);
}

int earthVariance(const EarthRecord& earth) { return (earth.globeSeed % 90) + 8; }

bool incursionShouldPop(unsigned long elapsedMs, bool alertShowing) {
  return !alertShowing && elapsedMs >= kIncursionIntervalMs;
}

void TvaSim::begin(unsigned long nowMs) {
  screen = TvaScreen::Search;
  progress = 0;
  alertShowing = false;
  exitRequested = false;
  lastEvent = "";
  phaseAt_ = nowMs;
  alertAt_ = nowMs;
}

void TvaSim::tick(unsigned long nowMs) {
  if (screen == TvaScreen::Search || screen == TvaScreen::Download) {
    const unsigned long elapsed = nowMs - phaseAt_;
    int next = static_cast<int>(elapsed / 180UL);
    if (next > 8) next = 8;
    progress = next;
    if (progress >= 8) {
      open(screen == TvaScreen::Download ? TvaScreen::Guide : TvaScreen::Monitor);
      phaseAt_ = nowMs;
      alertAt_ = nowMs;
      progress = 0;
    }
    return;
  }
  if (screen != TvaScreen::Incursion && incursionShouldPop(nowMs - alertAt_, alertShowing)) {
    popIncursion();
    alertAt_ = nowMs;
  }
}

int TvaSim::filterCount() const {
  int n = 0;
  for (int i = 0; i < kEarthCount; ++i) {
    if (catalogAtFilter(n) >= 0) {
      // counted below
    }
    const EarthRecord& earth = earthAt(i);
    const bool match = filter == EarthFilter::Comics   ? earthIsComics(earth)
                       : filter == EarthFilter::Pruned ? (earthLostCatalog(earth) || pruned_[i])
                                                       : !earthIsComics(earth);
    if (match) n++;
  }
  return n;
}

int TvaSim::catalogAtFilter(int filterIndex) const {
  int seen = 0;
  for (int i = 0; i < kEarthCount; ++i) {
    const EarthRecord& earth = earthAt(i);
    const bool match = filter == EarthFilter::Comics   ? earthIsComics(earth)
                       : filter == EarthFilter::Pruned ? (earthLostCatalog(earth) || pruned_[i])
                                                       : !earthIsComics(earth);
    if (!match) continue;
    if (seen == filterIndex) return i;
    seen++;
  }
  return -1;
}

int TvaSim::catalogIndex() const {
  const int idx = catalogAtFilter(selected);
  return idx < 0 ? 0 : idx;
}

const EarthRecord& TvaSim::current() const { return earthAt(catalogIndex()); }

EarthStatus TvaSim::statusOf(int index) const {
  index = clampIndex(index);
  if (pruned_[index]) return EarthStatus::Pruned;
  return earthAt(index).catalogStatus;
}

void TvaSim::setFilter(EarthFilter next) {
  filter = next;
  selected = 0;
  exitRequested = false;
}

void TvaSim::cycleFilter() {
  if (filter == EarthFilter::Mcu) setFilter(EarthFilter::Comics);
  else if (filter == EarthFilter::Comics) setFilter(EarthFilter::Pruned);
  else setFilter(EarthFilter::Mcu);
}

void TvaSim::stepAnim() {
  if (reducedMotion) return;
  animStep = (animStep + 1) % 8;
  globeStep = (globeStep + 1) % kGlobeSteps;
}

bool TvaSim::isFieldPruned(int index) const {
  if (index < 0 || index >= kEarthCount) return false;
  return pruned_[index];
}

int TvaSim::fieldPrunedCount() const {
  int n = 0;
  for (int i = 0; i < kEarthCount; ++i) {
    if (pruned_[i]) n++;
  }
  return n;
}

int TvaSim::catalogPrunedCount() const {
  int n = 0;
  for (int i = 0; i < kEarthCount; ++i) {
    const EarthStatus st = kEarths[i].catalogStatus;
    if (st == EarthStatus::Pruned || st == EarthStatus::Destroyed) n++;
  }
  return n;
}

void TvaSim::select(int index) {
  const int n = filterCount();
  if (n <= 0) {
    selected = 0;
    return;
  }
  if (index < 0) index = 0;
  if (index >= n) index = n - 1;
  selected = index;
  exitRequested = false;
}

void TvaSim::selectCatalog(int catalogIndex) {
  catalogIndex = clampIndex(catalogIndex);
  const EarthRecord& earth = earthAt(catalogIndex);
  if (earthIsComics(earth)) filter = EarthFilter::Comics;
  else if (earthLostCatalog(earth) || pruned_[catalogIndex]) filter = EarthFilter::Pruned;
  else filter = EarthFilter::Mcu;
  const int n = filterCount();
  selected = 0;
  for (int i = 0; i < n; ++i) {
    if (catalogAtFilter(i) == catalogIndex) {
      selected = i;
      break;
    }
  }
  exitRequested = false;
}

void TvaSim::stepCatalog(int delta) {
  int idx = catalogIndex() + delta;
  idx %= kEarthCount;
  if (idx < 0) idx += kEarthCount;
  selectCatalog(idx);
  rotate(delta);
}

void TvaSim::stepEarth(int delta) {
  const int n = filterCount();
  if (n <= 0) return;
  int next = (selected + delta) % n;
  if (next < 0) next += n;
  selected = next;
  rotate(delta);
  exitRequested = false;
}

void TvaSim::rotate(int delta) {
  int next = (globeStep + delta) % kGlobeSteps;
  if (next < 0) next += kGlobeSteps;
  globeStep = next;
}

void TvaSim::open(TvaScreen next) {
  screen = next;
  if (next != TvaScreen::Incursion) alertShowing = false;
  exitRequested = false;
}

bool TvaSim::pruneSelected() {
  const int index = catalogIndex();
  const EarthRecord& earth = earthAt(index);
  if (earth.sacred) {
    lastEvent = t("SACRED TIMELINE HOLDS", "GARIS MASA SUCI KEKAL");
    return false;
  }
  if (pruned_[index] || earthLostCatalog(earth)) {
    lastEvent = t("PRUNED", "DIPANGKAS");
    return false;
  }
  pruned_[index] = true;
  lastEvent = t("BRANCH PRUNED", "CABANG DIPANGKAS");
  return true;
}

void TvaSim::openTimeDoor() {
  screen = TvaScreen::Timeline;
  lastEvent = t("TIME DOOR OPEN", "PINTU MASA DIBUKA");
  alertShowing = false;
}

void TvaSim::openArchive() {
  setFilter(EarthFilter::Pruned);
  screen = TvaScreen::Archive;
  alertShowing = false;
}

void TvaSim::backToReality() {
  exitRequested = true;
  screen = TvaScreen::Monitor;
  alertShowing = false;
}

void TvaSim::popIncursion() { alertShowing = true; }

void TvaSim::openIncursion() {
  alertShowing = false;
  screen = TvaScreen::Incursion;
}

void TvaSim::dismissAlert() { alertShowing = false; }

void TvaSim::stepGuide(int delta) {
  guideIndex += delta;
  if (guideIndex < 0) guideIndex = 0;
  if (guideIndex >= kGuideCount) guideIndex = kGuideCount - 1;
}

void TvaSim::incursionPair(int& a, int& b) const {
  a = 0;
  b = 3;
  for (int i = 0; i < kEarthCount; ++i) {
    if (std::strcmp(earthAt(i).id, "e616") == 0) a = i;
    if (std::strcmp(earthAt(i).id, "e828") == 0) b = i;
  }
}

void TvaSim::preview(TvaScreen next, int progressValue, bool alert) {
  if (next == TvaScreen::Archive) setFilter(EarthFilter::Pruned);
  screen = next;
  progress = progressValue;
  if (progress < 0) progress = 0;
  if (progress > 8) progress = 8;
  alertShowing = alert;
  exitRequested = false;
}

}  // namespace tempad
