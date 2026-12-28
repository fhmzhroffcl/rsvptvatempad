package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.rsvp.ChapterText

data class GuideEntry(
    val titleEn: String,
    val titleBm: String,
    val bodyEn: String,
    val bodyBm: String
) {
    fun title(): String = if (L10n.isBm) titleBm else titleEn
    fun body(): String = if (L10n.isBm) bodyBm else bodyEn
}

/**
 * Field reader for the TVA Official Handbook. No complete official text of the
 * handbook is published. Entries are summaries of documented Loki season 2 facts,
 * plus one short attributed quotation. They are marked SOURCE NOTE. The last
 * entry is an original FIELD NOTE for this TemPad.
 */
object ObGuidebook {
    const val ID_EN = "builtin:guidebook-en"
    const val ID_BM = "builtin:guidebook-bm"

    val entries: List<GuideEntry> = listOf(
        GuideEntry(
            "01  SOURCE NOTE  FIRST EDITION",
            "01  NOTA SUMBER  EDISI PERTAMA",
            "SOURCE NOTE. The Time Variance Authority Official Handbook, also called the TVA Guidebook, was written by Ouroboros, head of Repairs and Advancement. A copy sat on every TVA desk. MCU Wiki, Loki 2.01. No complete chapter list of the printed book has been published.",
            "NOTA SUMBER. Buku Panduan Rasmi Penguatkuasa Variasi Masa, juga dipanggil Buku Panduan PVM, ditulis oleh Ouroboros, ketua Pembaikan dan Kemajuan. Satu naskhah ada di setiap meja PVM. Wiki MCU, Loki 2.01. Tiada senarai bab lengkap buku bercetak yang diterbitkan."
        ),
        GuideEntry(
            "02  SOURCE NOTE  QUOTED LINE",
            "02  NOTA SUMBER  BARIS DIPETIK",
            "SOURCE NOTE. Short quotation, Loki 2.01, as transcribed by the MCU Wiki. Ouroboros to Loki: \"There's one on every desk of the TVA. It's a detailed index of every mechanical classification and maintenance routine, in each sector, on every device, and inside every computer program at the TVA.\"",
            "NOTA SUMBER. Petikan pendek, Loki 2.01, seperti ditranskripsi Wiki MCU. Ouroboros kepada Loki: buku itu ada di setiap meja, dan ia indeks terperinci bagi setiap klasifikasi mekanikal dan rutin penyelenggaraan, pada setiap peranti dan di dalam setiap program komputer di PVM."
        ),
        GuideEntry(
            "03  SOURCE NOTE  TEMPORAL LOOM",
            "03  NOTA SUMBER  ALAT TENUN TEMPORAL",
            "SOURCE NOTE. The handbook includes the inner workings of TVA devices, including instructions for the Temporal Loom. Ouroboros gave Loki a copy when the Loom was overloaded by branching timelines, and said he had written it. MCU Wiki handbook page, Loki 2.01.",
            "NOTA SUMBER. Buku panduan merangkumi cara kerja peranti PVM, termasuk arahan Alat Tenun Temporal. Ouroboros memberi Loki satu naskhah apabila Alat Tenun dibebani garis masa bercabang, dan berkata dia yang menulisnya. Halaman buku panduan Wiki MCU, Loki 2.01."
        ),
        GuideEntry(
            "04  SOURCE NOTE  CASEY",
            "04  NOTA SUMBER  CASEY",
            "SOURCE NOTE. After the Sacred Timeline was allowed to branch, Casey carried a copy of the TVA Guidebook. MCU Wiki handbook page.",
            "NOTA SUMBER. Selepas Garis Masa Suci dibenarkan bercabang, Casey membawa satu naskhah Buku Panduan PVM. Halaman buku panduan Wiki MCU."
        ),
        GuideEntry(
            "05  SOURCE NOTE  CHICAGO",
            "05  NOTA SUMBER  CHICAGO",
            "SOURCE NOTE. In the 1860s, Ravonna Renslayer left a handbook for young Victor Timely in Chicago, following He Who Remains' plan. Timely built prototype devices from it, including a prototype Temporal Loom shown at the 1893 exposition. MCU Wiki, Loki 2.03. TVA Archive dates the drop to Chicago, 1868.",
            "NOTA SUMBER. Pada 1860-an, Ravonna Renslayer meninggalkan buku panduan untuk Victor Timely muda di Chicago, mengikut rancangan He Who Remains. Timely membina prototaip daripadanya, termasuk prototaip Alat Tenun Temporal di ekspo 1893. Wiki MCU, Loki 2.03. Arkib PVM mentarikhkan penghantaran itu ke Chicago, 1868."
        ),
        GuideEntry(
            "06  SOURCE NOTE  THE LOOP",
            "06  NOTA SUMBER  GELUNG",
            "SOURCE NOTE. Timely later meets Ouroboros and is glad to meet the author. Ouroboros says he learned what he knows from Timely. The handbook is the root of that loop: the book shapes Timely, and Timely shapes Ouroboros. TVA Archive handbook file, Loki 2.04.",
            "NOTA SUMBER. Timely kemudian bertemu Ouroboros dan gembira bertemu penulisnya. Ouroboros berkata dia belajar daripada Timely. Buku panduan ialah punca gelung itu: buku membentuk Timely, dan Timely membentuk Ouroboros. Fail buku panduan Arkib PVM, Loki 2.04."
        ),
        GuideEntry(
            "07  SOURCE NOTE  A.D. DOUG",
            "07  NOTA SUMBER  A.D. DOUG",
            "SOURCE NOTE. After the Temporal Loom is destroyed, Loki still has a copy. He gives the guidebook to A.D. Doug, the branched version of Ouroboros, so Doug can build a TemPad. MCU Wiki, Loki 2.05. TVA Archive says Doug builds a working TemPad over 19 months in Pasadena, 1994.",
            "NOTA SUMBER. Selepas Alat Tenun Temporal musnah, Loki masih ada satu naskhah. Dia memberi buku panduan kepada A.D. Doug, versi bercabang Ouroboros, supaya Doug dapat membina TemPad. Wiki MCU, Loki 2.05. Arkib PVM menyatakan Doug membina TemPad yang berfungsi dalam 19 bulan di Pasadena, 1994."
        ),
        GuideEntry(
            "08  SOURCE NOTE  SECOND EDITION",
            "08  NOTA SUMBER  EDISI KEDUA",
            "SOURCE NOTE. After the multiverse is freed, the reformed TVA publishes a new edition credited to Ouroboros and Victor Timely. MCU Wiki, Loki 2.06. The wiki marks the second-edition section as needing expansion. No full second-edition text was found.",
            "NOTA SUMBER. Selepas multiverse dibebaskan, PVM yang dibentuk semula menerbitkan edisi baharu yang dikreditkan kepada Ouroboros dan Victor Timely. Wiki MCU, Loki 2.06. Wiki menanda bahagian edisi kedua sebagai perlu dikembangkan. Tiada teks penuh edisi kedua ditemui."
        ),
        GuideEntry(
            "09  FIELD NOTE  THIS TEMPAD",
            "09  NOTA LAPANGAN  TEMPAD INI",
            "FIELD NOTE. Original note for this reader, not a handbook passage. Open an Earth on the monitor, read its designation and nexus line, prune a branch that is not sacred, and use TIME DOOR for the vertical timeline. BOOKMARKS in the reader stores more than one place in a book.",
            "NOTA LAPANGAN. Nota asal untuk pembaca ini, bukan petikan buku panduan. Buka satu Bumi pada monitor, baca penamaan dan baris nexus, pangkas cabang yang tidak suci, dan guna PINTU MASA untuk garis masa menegak. PENANDA dalam pembaca menyimpan lebih daripada satu tempat dalam buku."
        )
    )

    fun document(bm: Boolean = L10n.isBm): BookDocument {
        val chapters = entries.map { entry ->
            ChapterText(
                title = if (bm) entry.titleBm else entry.titleEn,
                text = if (bm) entry.bodyBm else entry.bodyEn
            )
        }
        return BookDocument(
            id = if (bm) ID_BM else ID_EN,
            title = if (bm) "BUKU PANDUAN PVM O.B." else "O.B. TVA HANDBOOK",
            chapters = chapters,
            sourceType = SourceType.SAMPLE
        )
    }
}
