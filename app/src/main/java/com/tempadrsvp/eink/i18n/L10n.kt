package com.tempadrsvp.eink.i18n

/**
 * Instant EN / Bahasa Melayu strings. Language is applied live; no restart.
 */
object L10n {
    const val EN = "en"
    const val BM = "bm"

    @Volatile
    var lang: String = EN

    val isBm: Boolean get() = lang == BM

    fun set(code: String) {
        lang = if (code == BM) BM else EN
    }

    fun toggle(): String {
        lang = if (isBm) EN else BM
        return lang
    }

    fun t(en: String, bm: String): String = if (isBm) bm else en

    fun org(): String = t("TVA", "PVM")
    fun orgFull(): String = t("TIME VARIANCE AUTHORITY", "PENGUATKUASA VARIASI MASA")
    fun sacredTimeline(): String = t("SACRED TIMELINE", "GARIS MASA SUCI")
    fun prune(): String = t("PRUNE", "PANGKAS")
    fun pruned(): String = t("PRUNED", "DIPANGKAS")
    fun branches(): String = t("BRANCHES", "CABANG")
    fun archive(): String = t("ARCHIVE", "ARKIB")
    fun importLabel(): String = t("IMPORT", "MUAT")
    fun resume(): String = t("RESUME", "SAMBUNG")
    fun set(): String = t("SET", "TETAPAN")
    fun play(): String = t("PLAY", "MAIN")
    fun pause(): String = t("PAUSE", "JEDA")
    fun page(): String = t("PAGE", "MUKA")
    fun prev(): String = t("PREV", "SEBELUM")
    fun next(): String = t("NEXT", "SETERUS")
    fun guidebook(): String = t("TVA GUIDEBOOK", "BUKU PANDUAN PVM")
    fun runOnboarding(): String = t("RUN ONBOARDING", "ULANG PANDUAN MULA")
    fun about(): String = t("ABOUT", "PERIHAL")
    fun builtBy(): String = t("Built by wartaai.com", "Dibina oleh wartaai.com")
    fun builtByFooter(): String = t("BUILT BY WARTAAI.COM", "DIBINA OLEH WARTAAI.COM")
    fun enterArchive(): String = t("ENTER ARCHIVE", "MASUK ARKIB")
    fun tempadReady(): String = t("TVA // TEMPAD READY", "PVM // TEMPAD SEDIA")
    fun langToggle(): String = "EN/BM"

    fun pageOf(current: Int, total: Int): String = "${page()} $current / $total"

    fun pruneLabel(current: Int, total: Int, unread: Int): String =
        "${page()} $current / $total · $unread ${branches()}"

    fun files(count: Int): String = t("$count FILES", "$count FAIL")

    fun newLabel(): String = t("NEW", "BAHARU")

    fun hold(): String = t("HOLD", "TAHAN")
    fun standby(): String = t("STANDBY", "SEDIA")
    fun playing(): String = t("PLAYING", "BERMAIN")
    fun loading(): String = t("LOADING", "MEMUAT")

    fun grantStorage(): String = t("GRANT STORAGE", "BENARKAN STORAN")
    fun allowStorage(): String = t("ALLOW STORAGE", "BENARKAN STORAN")
    fun storagePrompt(): String = t(
        "ALLOW STORAGE ACCESS TO SCAN /Books",
        "BENARKAN AKSES STORAN UNTUK IMBAS /Books"
    )
    fun granted(): String = t("GRANTED", "DIBENARKAN")
    fun required(): String = t("REQUIRED", "DIPERLUKAN")
    fun close(): String = t("CLOSE", "TUTUP")
    fun skip(): String = t("SKIP", "LANGKAU")
    fun back(): String = t("BACK", "KEMBALI")
    fun browseFolders(): String = t("BROWSE DEVICE FOLDERS", "LAYAR FOLDER PERANTI")
    fun pasteText(): String = t("PASTE TEXT", "TAMPAL TEKS")
    fun pasteHint(): String = t("Paste or type text for RSVP", "Tampal atau taip teks untuk RSVP")
    fun read(): String = t("READ", "BACA")
    fun cancel(): String = t("CANCEL", "BATAL")
    fun openInRsvp(): String = t("OPEN IN RSVP", "BUKA DALAM RSVP")
    fun timeDoor(): String = t("TIME DOOR", "PINTU MASA")
    fun guidebookTab(): String = t("GUIDEBOOK", "PANDUAN")
    fun simTab(): String = t("TEMPAD", "TEMPAD")
    fun emptyFolder(): String = t("EMPTY FOLDER", "FOLDER KOSONG")
    fun noBooks(): String = t("NO BOOKS IN FOLDER  —  TAP IMPORT", "TIADA BUKU  —  KETIK MUAT")
    fun tapCover(): String = t("TAP A COVER TO OPEN", "KETIK KULIT UNTUK BUKA")
    fun booksFolderSet(): String = t("BOOKS FOLDER SET", "FOLDER BUKU DITETAPKAN")
    fun noLastBook(): String = t("NO LAST BOOK", "TIADA BUKU TERAKHIR")
    fun lastBookMissing(): String = t("LAST BOOK MISSING", "BUKU TERAKHIR HILANG")
    fun unableToRead(): String = t("UNABLE TO READ FILE", "FAIL TIDAK DAPAT DIBACA")
    fun pickerUnavailable(): String = t("SYSTEM PICKER UNAVAILABLE", "PEMIILIH SISTEM TIADA")
    fun calibrating(): String = t("CALIBRATING TIMELINE...", "MENENTUKUR GARIS MASA...")
    fun extracting(): String = t("EXTRACTING TEXT...", "MENGEKSTRAK TEKS...")
    fun indexing(): String = t("INDEXING PAGES...", "MENGINDEKS MUKA...")
    fun scanningArchive(): String = t("SCANNING ARCHIVE...", "MENGIMBAS ARKIB...")
    fun offlineTerminal(): String = t("OFFLINE ARCHIVE TERMINAL", "TERMINAL ARKIB LUAR TALIAN")
    fun tempadModel(): String = "TEMPAD // RSVP-04 · XTEINK S4"
    fun settingsTitle(): String = t("TEMPAD SETTINGS", "TETAPAN TEMPAD")
    fun on(): String = t("ON", "HIDUP")
    fun off(): String = t("OFF", "MATI")
    fun light(): String = t("LIGHT", "CERAH")
    fun dark(): String = t("DARK", "GELAP")
    fun english(): String = "ENGLISH"
    fun bahasa(): String = "BAHASA MELAYU"
    fun language(): String = t("LANGUAGE", "BAHASA")
    fun welcomeTitle(): String = t("TEMPAD ARCHIVE TERMINAL", "TERMINAL ARKIB TEMPAD")
    fun welcomeBody(): String = t(
        "Horizontal e-ink RSVP reader for the Time Variance Authority field kit.",
        "Pembaca RSVP e-dakwat mendatar untuk kit lapangan Penguatkuasa Variasi Masa."
    )
    fun storageStepTitle(): String = t("STORAGE ACCESS", "AKSES STORAN")
    fun storageStepBody(): String = t(
        "TemPad scans /storage/emulated/0/Books for TXT, EPUB, and PDF.",
        "TemPad mengimbas /storage/emulated/0/Books untuk TXT, EPUB, dan PDF."
    )
    fun featuresTitle(): String = t("FIELD FEATURES", "CIRI LAPANGAN")
    fun setupTitle(): String = t("INITIAL SETTINGS", "TETAPAN AWAL")
    fun featureRsvp(): String = t(
        "Horizontal e-ink RSVP  ·  ORP / BIONIC / PHRASE",
        "RSVP e-dakwat mendatar  ·  ORP / BIONIC / FRASA"
    )
    fun featureTimeline(): String = t(
        "Scrubbable page-pruning Sacred Timeline",
        "Garis Masa Suci boleh dileret dengan pangkasan muka"
    )
    fun featureSim(): String = t(
        "TVA TemPad Simulation + O.B. Guidebook",
        "Simulasi TemPad PVM + Buku Panduan O.B."
    )
    fun universeId(): String = t("UNIVERSE ID", "ID ALAM")
    fun nexusEvent(): String = t("NEXUS EVENT", "PERISTIWA NEXUS")
    fun varianceEnergy(): String = t("VARIANCE ENERGY", "TENAGA VARIASI")
    fun coordinates(): String = t("COORDINATES", "KOORDINAT")
    fun telemetry(): String = t("TELEMETRY", "TELEMETRI")
    fun status(): String = t("STATUS", "STATUS")
    fun active(): String = t("ACTIVE", "AKTIF")
    fun doorOpen(): String = t("TIME DOOR OPEN", "PINTU MASA DIBUKA")
    fun branchPruned(): String = t("BRANCH PRUNED", "CABANG DIPANGKAS")
    fun sacredHold(): String = t("SACRED TIMELINE HOLDS", "GARIS MASA SUCI KEKAL")
    fun noText(): String = t("NO TEXT", "TIADA TEKS")
    fun shelf(): String = t("SHELF", "RAK")
    fun clear(): String = "CLR"
    fun up(): String = t("UP", "ATAS")
    fun setFolder(): String = t("SET FOLDER", "TETAP FOLDER")
    fun browse(): String = t("BROWSE", "LAYAR")
    fun wpm(): String = "WPM"
    fun mode(): String = t("MODE", "MOD")
    fun chunk(): String = t("CHUNK", "POTONGAN")
    fun focal(): String = t("FOCAL", "FOKUS")
    fun anchor(): String = t("ANCHOR", "SAUH")
    fun wpmStep(): String = t("WPM STEP", "LANGKAH WPM")
    fun pauseWeight(): String = t("PAUSE WEIGHT", "BERAT JEDA")
    fun warmup(): String = t("WARM-UP RAMP", "PEMANASAN")
    fun rewind(): String = t("REWIND ON RESUME", "PUTAR SEMULA")
    fun font(): String = t("FONT", "FON")
    fun fontSize(): String = t("FONT SIZE", "SAIZ FON")
    fun autoClear(): String = t("AUTO-CLEAR", "AUTO-BERSIH")
    fun fastEpd(): String = t("ROCKCHIP FAST EPD", "EPD PANTAS ROCKCHIP")
    fun theme(): String = t("THEME", "TEMA")
    fun keys(): String = t("VOL / PAGE KEYS", "KEKUNCI VOL / MUKA")
    fun jump(): String = t("JUMP SIZE", "SAIZ LOMPAT")
    fun device(): String = t("DEVICE", "PERANTI")
    fun books(): String = t("BOOKS", "BUKU")
    fun rsvpMode(): String = t("RSVP MODE", "MOD RSVP")
    fun pacing(): String = t("PACING", "RENTAK")
    fun display(): String = t("DISPLAY", "PAPARAN")
    fun sectionKeys(): String = t("KEYS", "KEKUNCI")
    fun onboardingStep(step: Int, total: Int = 4): String =
        t("STEP $step / $total", "LANGKAH $step / $total")
    fun versionLabel(): String = "TemPad RSVP  v5.3.0"
    fun bookmarks(): String = t("BOOKMARKS", "PENANDA")
    fun bookmark(): String = t("BOOKMARK", "PENANDA")
    fun chapters(): String = t("CHAPTERS", "BAB")
    fun contents(): String = t("CONTENTS", "KANDUNGAN")
    fun prevChapter(): String = t("PREV CHAP", "BAB SEBELUM")
    fun nextChapter(): String = t("NEXT CHAP", "BAB SETERUS")
    fun rename(): String = t("RENAME", "NAMA SEMULA")
    fun delete(): String = t("DELETE", "PADAM")
    fun jumpTo(): String = t("JUMP", "LOMPAT")
    fun bookmarkSaved(): String = t("BOOKMARK SAVED", "PENANDA DISIMPAN")
    fun noBookmarks(): String = t("NO BOOKMARKS", "TIADA PENANDA")
    fun backToReality(): String = t("BACK TO REALITY", "KEMBALI REALITI")
    fun incursionAlert(): String = t("INCURSION ALERT", "AMARAN INKURSI")
    fun collisionWarning(): String = t("WARNING: COLLISION DETECTED", "AMARAN: PERLANGGARAN DIKESAN")
    fun selectProgram(): String = t("SELECT PROGRAM", "PILIH PROGRAM")
    fun searching(): String = t("SEARCHING..", "MENCARI..")
    fun downloading(): String = t("DOWNLOADING", "MEMUAT TURUN")
    fun confirmIdentity(): String = t("CONFIRM IDENTITY", "SAHKAN IDENTITI")
    fun variantDetected(): String = t("VARIANT DETECTED", "VARIAN DIKESAN")
    fun redline(): String = t("REDLINE IMMINENT", "GARIS MERAH HAMPIR")
    fun prunedEarths(): String = t("PRUNED EARTHS", "BUMI DIPANGKAS")
    fun earthLineup(): String = t("EARTH LINEUP", "BARISAN BUMI")
    fun chronomonitor(): String = t("CHRONOMONITOR", "KRONOMONITOR")
    fun hardware(): String = "XTEINK S4 · Rockchip RK3326 · 32-bit Android 11 Go · 800×480 E-Ink"
    fun repo(): String = "github.com/fhmzhroffcl/rsvptvatempad"
    fun credits(): String = t(
        "KOReader Rockchip EPD  ·  PDFBox-Android / PdfRenderer  ·  Jsoup EPUB spine  ·  Spritz-style ORP RSVP",
        "EPD Rockchip KOReader  ·  PDFBox-Android / PdfRenderer  ·  tulang EPUB Jsoup  ·  RSVP ORP gaya Spritz"
    )
    fun pauseOff(): String = off()
    fun pauseMild(): String = t("MILD", "RINGAN")
    fun pauseNormal(): String = t("NORMAL", "BIASA")
    fun pauseHeavy(): String = t("HEAVY", "BERAT")
    fun rewindOff(): String = off()
    fun rewind3(): String = t("3 WORDS", "3 PERKATAAN")
    fun rewind5(): String = t("5 WORDS", "5 PERKATAAN")
    fun rewindSentence(): String = t("SENTENCE", "AYAT")
    fun keysSentence(): String = t("SENTENCE", "AYAT")
    fun keysWpm(): String = "WPM +/-"
    fun keysPlay(): String = t("PLAY/PAUSE", "MAIN/JEDA")
    fun jumpSentence(): String = t("SENTENCE", "AYAT")
    fun jumpWords(): String = t("10 WORDS", "10 PERKATAAN")
    fun jumpParagraph(): String = t("PARAGRAPH", "PERENGGAN")
    fun focalBold(): String = t("BOLD+TICKS", "TEBAL+TANDA")
    fun focalInvert(): String = t("INVERT BOX", "KOTAK SONGSANG")
    fun focalUnderline(): String = t("UNDERLINE", "GARIS BAWAH")
    fun focalNone(): String = t("NONE", "TIADA")
    fun phrase(): String = t("PHRASE", "FRASA")
    fun pasted(): String = t("PASTED TEXT", "TEKS DITAMPAL")
    fun sampleTitle(): String = t("TVA FIELD BRIEFING", "TAKLIMAT LAPANGAN PVM")
    fun guidebookTitle(): String = t("O.B. TVA HANDBOOK", "BUKU PANDUAN PVM O.B.")
    fun tapCenter(): String = t("TAP CENTER OR [PLAY]", "KETIK TENGAH ATAU [MAIN]")
}
