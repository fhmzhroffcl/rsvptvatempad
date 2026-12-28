package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n

enum class EarthStatus { SACRED, ACTIVE, PRUNED, INCURSION }

/**
 * One canonically named Earth. [sourceNote] is the citation kept with the record.
 * A field prune can override [catalogStatus] to PRUNED; the catalog value stays.
 */
data class EarthRecord(
    val id: String,
    val designation: String,
    val nameEn: String,
    val nameBm: String,
    val sourceEn: String,
    val sourceBm: String,
    val catalogStatus: EarthStatus,
    val nexusEn: String,
    val nexusBm: String,
    val sourceNote: String,
    val sacred: Boolean,
    val globeSeed: Int
) {
    fun name(): String = if (L10n.isBm) nameBm else nameEn
    fun source(): String = if (L10n.isBm) sourceBm else sourceEn
    fun nexus(): String = if (L10n.isBm) nexusBm else nexusEn
}

/**
 * Named Earths only. Numbers come from the cited pages.
 *
 * Earth-838 is the Illuminati reality in Doctor Strange in the Multiverse of Madness.
 * It is not The Fantastic Four: First Steps. That designation is Earth-828.
 *
 * Earth-199999 is the Marvel Comics / handbook label for the MCU. On screen,
 * Multiverse of Madness calls that same reality Earth-616.
 *
 * Earth-TRN414 is a Marvel Database temporary number for the revised Fox X-Men
 * timeline. Deadpool & Wolverine identifies the X-Men universe on screen as Earth-10005.
 *
 * Earth-1127 is the Doomsday Spider-Man universe. The MCU wiki distinguishes it
 * from the Organic Webbing Spider-Man universe, Earth-96283.
 *
 * Ms. Marvel's Kamala Khan is an Earth-616 character. No separate MCU Earth number
 * was found for that series, so none is invented here.
 */
object EarthCatalog {
    val earths: List<EarthRecord> = listOf(
        EarthRecord(
            id = "e616",
            designation = "EARTH-616",
            nameEn = "SACRED TIMELINE",
            nameBm = "GARIS MASA SUCI",
            sourceEn = "MCU, named on screen in Multiverse of Madness",
            sourceBm = "MCU, dinamakan dalam Multiverse of Madness",
            catalogStatus = EarthStatus.SACRED,
            nexusEn = "Main MCU reality. Doomsday ends as Earth-616 and Earth-828 collide.",
            nexusBm = "Realiti utama MCU. Doomsday berakhir apabila Earth-616 dan Earth-828 berlanggar.",
            sourceNote = "Wikipedia, Multiverse (Marvel Cinematic Universe): the MCU is designated Earth-616 from Doctor Strange in the Multiverse of Madness (2022). MCU Wiki, List of Alternate Universes, uses the same designation and notes the handbook alias Earth-199999. Wikipedia, Avengers: Doomsday plot: only Earth-10005, Earth-828, and Earth-616 remain, then the last two universes collide.",
            sacred = true,
            globeSeed = 616
        ),
        EarthRecord(
            id = "e199999",
            designation = "EARTH-199999",
            nameEn = "MCU HANDBOOK ALIAS",
            nameBm = "ALIAS BUKU PANDUAN MCU",
            sourceEn = "Marvel Comics Official Handbook; same reality as Earth-616",
            sourceBm = "Buku Panduan Rasmi Marvel Comics; realiti sama dengan Earth-616",
            catalogStatus = EarthStatus.SACRED,
            nexusEn = "Older handbook number for the MCU. Not a separate Fantastic Four world.",
            nexusBm = "Nombor buku panduan lama untuk MCU. Bukan dunia Fantastic Four yang berasingan.",
            sourceNote = "Wikipedia, Multiverse (Marvel Cinematic Universe): the MCU was originally designated Earth-199999 by Marvel Comics and outside media, and is designated Earth-616 on screen from Multiverse of Madness. MCU Wiki list introduction says the same. Simple English Wikipedia, Avengers: Doomsday, writes Earth-199999 (often referred to as Earth-616).",
            sacred = true,
            globeSeed = 199
        ),
        EarthRecord(
            id = "e838",
            designation = "EARTH-838",
            nameEn = "ILLUMINATI EARTH",
            nameBm = "BUMI ILLUMINATI",
            sourceEn = "Doctor Strange in the Multiverse of Madness",
            sourceBm = "Doctor Strange in the Multiverse of Madness",
            catalogStatus = EarthStatus.PRUNED,
            nexusEn = "Illuminati reality. Reed Richards sits on that council. Not Earth-828.",
            nexusBm = "Realiti Illuminati. Reed Richards duduk dalam majlis itu. Bukan Earth-828.",
            sourceNote = "MCU Wiki, Earth-838: parallel reality in Doctor Strange in the Multiverse of Madness where the Illuminati formed; the council includes Mister Fantastic. Status on that page: Destroyed, citation Avengers: Doomsday. Wikipedia Multiverse article: Strange and America Chavez are captured by the Illuminati in Earth-838. This is not The Fantastic Four: First Steps.",
            sacred = false,
            globeSeed = 838
        ),
        EarthRecord(
            id = "e828",
            designation = "EARTH-828",
            nameEn = "FIRST STEPS EARTH",
            nameBm = "BUMI FIRST STEPS",
            sourceEn = "The Fantastic Four: First Steps",
            sourceBm = "The Fantastic Four: First Steps",
            catalogStatus = EarthStatus.INCURSION,
            nexusEn = "Retro-futurist Fantastic Four Earth. One of the last two universes in Doomsday.",
            nexusBm = "Bumi Fantastic Four retro-futuristik. Salah satu daripada dua alam terakhir dalam Doomsday.",
            sourceNote = "MCU Wiki list, The Fantastic Four: First Steps: Earth-828, the reality where the Fantastic Four formed in 1961. Wikipedia Multiverse: Earth-828 is monitored by the TVA and separate from the Sacred Timeline. ScreenRant, 11 Dec 2026, confirms Earth-828 for Doomsday. Wikipedia Doomsday plot: Earth-828 is one of the three remaining universes, then collides with Earth-616.",
            sacred = false,
            globeSeed = 828
        ),
        EarthRecord(
            id = "e10005",
            designation = "EARTH-10005",
            nameEn = "X-MEN EARTH",
            nameBm = "BUMI X-MEN",
            sourceEn = "Fox X-Men films; Deadpool & Wolverine; Avengers: Doomsday",
            sourceBm = "Filem X-Men Fox; Deadpool & Wolverine; Avengers: Doomsday",
            catalogStatus = EarthStatus.PRUNED,
            nexusEn = "On-screen X-Men designation. Wikipedia's Doomsday plot says Doom destroys this Earth.",
            nexusBm = "Penamaan X-Men di skrin. Plot Doomsday di Wikipedia menyatakan Doom memusnahkan Bumi ini.",
            sourceNote = "MCU Wiki list, Deadpool & Wolverine and Avengers: Doomsday: Earth-10005. Wikipedia Multiverse: Earth-10005 is monitored by the TVA. Wikipedia, Avengers: Doomsday plot: Doom turns the Earth-10005 cannon on its own world and destroys it. ScreenRant, 11 Dec 2026, listed Earth-10005 among confirmed Doomsday universes before release.",
            sacred = false,
            globeSeed = 10005
        ),
        EarthRecord(
            id = "e1127",
            designation = "EARTH-1127",
            nameEn = "DOOMSDAY SPIDER-MAN",
            nameBm = "SPIDER-MAN DOOMSDAY",
            sourceEn = "Avengers: Doomsday; distinct from Earth-96283",
            sourceBm = "Avengers: Doomsday; berbeza daripada Earth-96283",
            catalogStatus = EarthStatus.PRUNED,
            nexusEn = "Spider-Man universe that wars with Earth-10005, then is destroyed by the antimatter bomb.",
            nexusBm = "Alam Spider-Man yang berperang dengan Earth-10005, kemudian dimusnahkan bom antijirim.",
            sourceNote = "Wikipedia, Avengers: Doomsday cast and plot: Tobey Maguire's Peter Parker is from Earth-1127; Magneto detonates the bomb and destroys Parker's universe. MCU Wiki, Earth-1127: destroyed by the Anti-Matter Bomb; the page says the Organic Webbing Spider-Man universe is a different entry. Wikipedia Multiverse: Earth-1127 is shown on a TVA monitor at war with Earth-10005.",
            sacred = false,
            globeSeed = 1127
        ),
        EarthRecord(
            id = "e1438",
            designation = "EARTH-1438",
            nameEn = "STARK SOLUTIONS",
            nameBm = "STARK SOLUTIONS",
            sourceEn = "Avengers: Doomsday",
            sourceBm = "Avengers: Doomsday",
            catalogStatus = EarthStatus.PRUNED,
            nexusEn = "Tony Stark's Earth. The MCU wiki says it is destroyed in an incursion.",
            nexusBm = "Bumi Tony Stark. Wiki MCU menyatakan ia dimusnahkan dalam inkursi.",
            sourceNote = "MCU Wiki, List of Alternate Universes, Avengers: Doomsday: Earth-1438 is a universe home to Tony Stark and Stark Solutions that is destroyed in an incursion. Wikipedia Doomsday plot: a spacecraft carries a version of Stark from Earth-1438 who escaped an incursion.",
            sacred = false,
            globeSeed = 1438
        ),
        EarthRecord(
            id = "e96283",
            designation = "EARTH-96283",
            nameEn = "RAIMI SPIDER-MAN",
            nameBm = "SPIDER-MAN RAIMI",
            sourceEn = "Spider-Man: No Way Home; MCU Wiki number",
            sourceBm = "Spider-Man: No Way Home; nombor Wiki MCU",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Organic-webbing Spider-Man universe. The wiki marks the number as mentioned, not spoken.",
            nexusBm = "Alam Spider-Man sarang organik. Wiki menanda nombor itu disebut, bukan diucapkan.",
            sourceNote = "MCU Wiki list, Spider-Man: No Way Home: Organic Webbing Spider-Man Universe (Earth-96283), marked mentioned. MCU Wiki Earth-1127 points readers to this separate entry for Peter-Two's home.",
            sacred = false,
            globeSeed = 96283
        ),
        EarthRecord(
            id = "e120703",
            designation = "EARTH-120703",
            nameEn = "WEBB SPIDER-MAN",
            nameBm = "SPIDER-MAN WEBB",
            sourceEn = "Spider-Man: No Way Home; MCU Wiki number",
            sourceBm = "Spider-Man: No Way Home; nombor Wiki MCU",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Amazing Spider-Man continuity, pulled into No Way Home.",
            nexusBm = "Kesinambungan Amazing Spider-Man, ditarik ke No Way Home.",
            sourceNote = "MCU Wiki list, Spider-Man: No Way Home: Amazing Spider-Man Universe (Earth-120703), marked mentioned.",
            sacred = false,
            globeSeed = 120703
        ),
        EarthRecord(
            id = "e688",
            designation = "EARTH-688",
            nameEn = "VENOM EARTH",
            nameBm = "BUMI VENOM",
            sourceEn = "Venom films; MCU Wiki number",
            sourceBm = "Filem Venom; nombor Wiki MCU",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Eddie Brock and Venom. The wiki places this universe beside the No Way Home crossings.",
            nexusBm = "Eddie Brock dan Venom. Wiki meletakkan alam ini di sisi lintasan No Way Home.",
            sourceNote = "MCU Wiki list, Spider-Man: No Way Home section: Lethal Protector Venom Universe (Earth-688). Wikipedia Multiverse notes that Across the Spider-Verse gives Brock's home world as Earth-688.",
            sacred = false,
            globeSeed = 688
        ),
        EarthRecord(
            id = "e121698",
            designation = "EARTH-121698",
            nameEn = "2005 FANTASTIC FOUR",
            nameBm = "FANTASTIC FOUR 2005",
            sourceEn = "2005 Fantastic Four films; Deadpool & Wolverine mention",
            sourceBm = "Filem Fantastic Four 2005; disebut dalam Deadpool & Wolverine",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "The 2005 Fantastic Four reality. Not Earth-828 and not Earth-838.",
            nexusBm = "Realiti Fantastic Four 2005. Bukan Earth-828 dan bukan Earth-838.",
            sourceNote = "MCU Wiki list, Deadpool & Wolverine: Void-Analyzing Fantastic Four Universe (Earth-121698), the reality in which the Fantastic Four formed in 2004, marked indirectly mentioned.",
            sacred = false,
            globeSeed = 121698
        ),
        EarthRecord(
            id = "e82111",
            designation = "EARTH-82111",
            nameEn = "CAPTAIN CARTER",
            nameBm = "KAPTEN CARTER",
            sourceEn = "What If...?",
            sourceBm = "What If...?",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Peggy Carter takes the serum. Wiki number for the Captain Carter universe.",
            nexusBm = "Peggy Carter mengambil serum. Nombor wiki untuk alam Kapten Carter.",
            sourceNote = "MCU Wiki list, What If...?: Super Soldier Peggy Carter Universe (Earth-82111), What If...? 1.01.",
            sacred = false,
            globeSeed = 82111
        ),
        EarthRecord(
            id = "e21818",
            designation = "EARTH-21818",
            nameEn = "STAR-LORD T'CHALLA",
            nameBm = "STAR-LORD T'CHALLA",
            sourceEn = "What If...?",
            sourceBm = "What If...?",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "T'Challa is taken by the Ravagers instead of Peter Quill.",
            nexusBm = "T'Challa dibawa Ravagers, bukan Peter Quill.",
            sourceNote = "MCU Wiki list, What If...?: Ravager T'Challa Universe (Earth-21818), What If...? 1.02.",
            sacred = false,
            globeSeed = 21818
        ),
        EarthRecord(
            id = "e89521",
            designation = "EARTH-89521",
            nameEn = "ZOMBIE OUTBREAK",
            nameBm = "WABAK ZOMBI",
            sourceEn = "What If...?",
            sourceBm = "What If...?",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Quantum Realm infection spreads. Wiki number for the zombie What If universe.",
            nexusBm = "Jangkitan Alam Kuantum merebak. Nombor wiki untuk alam What If zombi.",
            sourceNote = "MCU Wiki list, What If...?: Zombie Outbreak Universe (Earth-89521), What If...? 1.05.",
            sacred = false,
            globeSeed = 89521
        ),
        EarthRecord(
            id = "e-trn414",
            designation = "EARTH-TRN414",
            nameEn = "REVISED X-MEN CUT",
            nameBm = "POTONGAN X-MEN DISEMAK",
            sourceEn = "Marvel Database temporary number; not the on-screen Deadpool label",
            sourceBm = "Nombor sementara Marvel Database; bukan label Deadpool di skrin",
            catalogStatus = EarthStatus.ACTIVE,
            nexusEn = "Database label for the post-Days of Future Past films. On screen, that franchise is Earth-10005.",
            nexusBm = "Label pangkalan data untuk filem selepas Days of Future Past. Di skrin, francais itu Earth-10005.",
            sourceNote = "Marvel Database, Earth-TRN414 (marvel.fandom.com/wiki/Earth-TRN414): temporary reality number. Marvel Database discussion pages describe TRN414 as the revised X-Men timeline after Days of Future Past, and note that Deadpool & Wolverine uses Earth-10005. TRN means Temporary Reality Number. The live page fetch was blocked; the designation is taken from the Marvel Database search result and those notes.",
            sacred = false,
            globeSeed = 414
        )
    )

    fun byId(id: String): EarthRecord = earths.first { it.id == id }

    fun indexOf(id: String): Int = earths.indexOfFirst { it.id == id }
}
