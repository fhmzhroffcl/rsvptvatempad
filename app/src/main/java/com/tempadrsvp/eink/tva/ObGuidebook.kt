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

object ObGuidebook {
    const val ID_EN = "builtin:guidebook-en"
    const val ID_BM = "builtin:guidebook-bm"

    val entries: List<GuideEntry> = listOf(
        GuideEntry(
            "01  SACRED TIMELINE",
            "01  GARIS MASA SUCI",
            "The Sacred Timeline is the approved sequence of events. Every cleared page is pruned back into a single spine. Unread pages remain as thin branches until the cursor reaches them.",
            "Garis Masa Suci ialah urutan peristiwa yang diluluskan. Setiap muka yang selesai dipangkas menjadi satu tulang. Muka yang belum dibaca kekal sebagai cabang nipis sehingga kursor sampai."
        ),
        GuideEntry(
            "02  NEXUS EVENTS",
            "02  PERISTIWA NEXUS",
            "A Nexus Event is a choice that can branch a universe off the Sacred Timeline. Analysts mark the variance, then decide whether the branch may stand or must be reset.",
            "Peristiwa Nexus ialah pilihan yang boleh mencabangkan alam daripada Garis Masa Suci. Penganalisis menanda variasi, kemudian memutuskan sama ada cabang boleh kekal atau mesti ditetapkan semula."
        ),
        GuideEntry(
            "03  TEMPAD OPERATION",
            "03  OPERASI TEMPAD",
            "Select a universe on the TemPad monitor. Read Universe ID, Nexus Event, Variance Energy, and Coordinates. Use TIME DOOR to jump. Keep the device offline. The archive stays on local storage.",
            "Pilih alam pada monitor TemPad. Baca ID Alam, Peristiwa Nexus, Tenaga Variasi, dan Koordinat. Guna PINTU MASA untuk melompat. Pastikan peranti luar talian. Arkib kekal pada storan tempatan."
        ),
        GuideEntry(
            "04  RESET CHARGES",
            "04  CAJ TETAPAN SEMULA",
            "A Reset Charge collapses a branched event and returns the line to its intended course. On this TemPad, CLR is the field reset: a full invert flash that clears e-ink ghosting.",
            "Caj Tetapan Semula meruntuhkan peristiwa bercabang dan mengembalikan garis kepada laluan yang dimaksudkan. Pada TemPad ini, CLR ialah tetapan semula lapangan: kilat songsang penuh yang membersihkan bayang e-dakwat."
        ),
        GuideEntry(
            "05  PRUNING PROTOCOL",
            "05  PROTOKOL PANGKASAN",
            "Prune only the active branch. Sacred lines hold. After a prune, the timeline cursor advances and the collapsed branch leaves the monitor. Confirm the remaining branch count before the next door.",
            "Pangkas hanya cabang aktif. Garis suci kekal. Selepas pangkasan, kursor garis masa mara dan cabang yang runtuh hilang dari monitor. Sahkan baki cabang sebelum pintu seterusnya."
        ),
        GuideEntry(
            "06  TIME LOOM",
            "06  ALAT TENUN MASA",
            "The Time Loom weaves remaining branches into a readable line. RSVP locks one focal letter so the eye stays still while the text advances. Resume from the last cleared word.",
            "Alat Tenun Masa menenun baki cabang menjadi garis yang boleh dibaca. RSVP mengunci satu huruf fokus supaya mata kekal diam sementara teks mara. Sambung dari perkataan terakhir yang dibersihkan."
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
