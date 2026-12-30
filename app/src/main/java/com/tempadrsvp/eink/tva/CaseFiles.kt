package com.tempadrsvp.eink.tva

import com.tempadrsvp.eink.i18n.L10n
import com.tempadrsvp.eink.parse.BookDocument
import com.tempadrsvp.eink.parse.SourceType
import com.tempadrsvp.eink.rsvp.ChapterText

/**
 * Readable TVA case files for every catalog Earth. Bodies are written in
 * report voice from the sourced catalog notes. Spoilers are allowed.
 */
object CaseFiles {
    const val MIN_SUMMARY = 280

    fun summary(earth: EarthRecord, bm: Boolean = L10n.isBm): String =
        paragraphs(earth, bm).joinToString("\n\n")

    fun paragraphs(earth: EarthRecord, bm: Boolean = L10n.isBm): List<String> {
        val report = if (bm) REPORTS_BM[earth.id] else REPORTS_EN[earth.id]
        val body = report ?: fallback(earth, bm)
        return body.map { it.replace(Regex("\\s+"), " ").trim() }.filter { it.isNotEmpty() }
    }

    fun lines(earth: EarthRecord, statusLabel: String, widthChars: Int = 78): List<String> {
        val bm = L10n.isBm
        val head = listOf(
            "${if (bm) "FAIL KES" else "CASE FILE"}  ${earth.designation}  $statusLabel",
            earth.name(),
            earth.source()
        )
        val body = ArrayList<String>()
        paragraphs(earth, bm).forEach { para ->
            if (body.isNotEmpty()) body.add("")
            body.addAll(wrap(para, widthChars))
        }
        return head + listOf("") + body
    }

    fun document(earth: EarthRecord): BookDocument {
        val title = "${earth.designation}  ${earth.name()}"
        return BookDocument(
            id = "case:${earth.id}",
            title = title,
            chapters = listOf(ChapterText(title, summary(earth))),
            sourceType = SourceType.SAMPLE
        )
    }

    fun archiveDocument(earths: List<EarthRecord>): BookDocument {
        val chapters = earths.map { earth ->
            ChapterText("${earth.designation}  ${earth.name()}", summary(earth))
        }
        return BookDocument(
            id = "case:archive-all",
            title = if (L10n.isBm) "ARKIB FAIL KES PVM" else "TVA ARCHIVE CASE FILES",
            chapters = chapters.ifEmpty { listOf(ChapterText("EMPTY", "NO CASE FILES")) },
            sourceType = SourceType.SAMPLE
        )
    }

    fun wrap(text: String, widthChars: Int): List<String> {
        val words = text.split(' ').filter { it.isNotEmpty() }
        val lines = ArrayList<String>()
        val cur = StringBuilder()
        words.forEach { word ->
            if (cur.length + word.length + 1 > widthChars) {
                lines.add(cur.toString())
                cur.setLength(0)
            }
            if (cur.isNotEmpty()) cur.append(' ')
            cur.append(word)
        }
        if (cur.isNotEmpty()) lines.add(cur.toString())
        return lines
    }

    private fun fallback(earth: EarthRecord, bm: Boolean): List<String> =
        if (bm) listOf(
            "${earth.designation} ialah ${earth.nameBm}. Sumber: ${earth.sourceBm}. Penduduk yang dinamakan: ${earth.charactersBm}.",
            earth.nexusBm,
            "Rekod ditutup pada status ${earth.catalogStatus.name}."
        ) else listOf(
            "${earth.designation} is ${earth.nameEn}. Source: ${earth.sourceEn}. Named residents: ${earth.charactersEn}.",
            earth.nexusEn,
            "The record ends on status ${earth.catalogStatus.name}."
        )

    private val REPORTS_EN = mapOf(
        "e616" to listOf(
            "Earth-616 is the main MCU reality. Doctor Strange in the Multiverse of Madness names this world Earth-616 on screen. The residents on record are the Avengers, the New Avengers, and Steve Rogers. This is the prime MCU Earth, separate from the comics Earth that uses the same number.",
            "The published Doomsday record says the remaining worlds narrow until only Earth-10005, Earth-828, and Earth-616 are left. The last collision is Earth-616 against Earth-828. Doctor Doom then builds Battleworld from the wreck of those realities. Wikipedia's Multiverse note and the published Doomsday plot both record that ending.",
            "The world is destroyed in that collision. Doom's new world is built from what remains of Earth-616 and Earth-828. Source: MCU, named on screen in Multiverse of Madness, with the ending taken from the published Doomsday plot.",
        ),
        "e199999" to listOf(
            "Earth-199999 is the older Marvel Comics Official Handbook number for the MCU. Wikipedia records that the comics designated the MCU Earth-199999, and that on screen from Multiverse of Madness the same reality is Earth-616. It is not a separate Fantastic Four world and it is not a second prime timeline.",
            "The residents are the same as the MCU Earth-616 record: the Avengers, the New Avengers, and Steve Rogers. Both numbers are published, so both names stay on the timeline. No separate nexus event is recorded for the handbook alias.",
            "The world is lost with Earth-616 when Doomsday ends and the last two universes collide. Source: Marvel Comics Official Handbook, and the Wikipedia Multiverse note that both numbers name the same MCU reality.",
        ),
        "e838" to listOf(
            "Earth-838 is the Illuminati reality from Doctor Strange in the Multiverse of Madness. Named residents include the Illuminati, Captain Carter, Mister Fantastic, Professor X, and Black Bolt. This is not Earth-828 and not the 2005 Fantastic Four films. The Captain Carter on this Illuminati is not the What If Captain Carter of Earth-82111.",
            "Strange and America Chavez are captured by the Illuminati on this Earth. Their Strange caused an incursion. Wikipedia's Multiverse note records that capture. The Illuminati event is the Multiverse of Madness capture, not the First Steps collision. Captain Carter, Mister Fantastic, Professor X, and Black Bolt sit with that Illuminati.",
            "The world is destroyed. The MCU Wiki cites Avengers: Doomsday for that ending. Source: Multiverse of Madness, the Wikipedia Multiverse note, and the MCU Wiki Earth-838 page.",
        ),
        "e828" to listOf(
            "Earth-828 is the Fantastic Four and Doctor Doom Earth of The Fantastic Four: First Steps. Named residents are Reed Richards, Sue Storm, Johnny Storm, Ben Grimm, and Victor von Doom. It is a separate reality from Earth-838 and from the 2005 Fantastic Four films.",
            "The published Doomsday plot leaves Earth-828 among the last worlds, with Earth-10005 and Earth-616. The last collision is with Earth-616. Doom then builds Battleworld from the remnants of the collided realities. Reed Richards, Sue Storm, Johnny Storm, and Ben Grimm stand with Victor von Doom on this First Steps Earth.",
            "The world is destroyed after that collision with Earth-616. The MCU Wiki cites Avengers: Doomsday for the destroyed status. Source: The Fantastic Four: First Steps, Avengers: Doomsday, and the MCU Wiki Earth-828 page.",
        ),
        "e10005" to listOf(
            "Earth-10005 is the Fox X-Men continuity used on screen in Deadpool and Wolverine. Named residents include Wolverine, Deadpool, Cyclops, Magneto, Professor X, and Beast. Deadpool and Wolverine is set largely on this Earth and in the Void. The Marvel Database number Earth-TRN414 is a separate label for the same franchise and does not replace the on-screen name.",
            "The published Doomsday plot records a war with Earth-1127. Earth-10005 survives that war by destroying Earth-1127. Doom then turns the Earth-10005 cannon on this world and destroys it. After that war the plot says only Earth-10005, Earth-828, and Earth-616 remain, before this world is lost.",
            "The world is destroyed. Source: the Fox X-Men films, Deadpool and Wolverine, Avengers: Doomsday, and the MCU Wiki Earth-10005 page.",
        ),
        "e1127" to listOf(
            "Earth-1127 is the Doomsday Spider-Man universe protected by a version of Peter Parker. The MCU Wiki keeps Earth-96283 as a separate Organic Webbing entry. The named resident is Peter Parker. The Raimi number and this Doomsday number are not the same universe.",
            "Earth-1127 wars with Earth-10005. Magneto detonates the antimatter bomb and destroys Parker's universe. Wikipedia's Doomsday plot records that destruction. The MCU Wiki list says Earth-1127 collided with Earth-10005. The Doomsday sources name Earth-1127 for Parker's universe, and the Raimi organic-webbing Spider-Man universe stays on the separate number Earth-96283. Peter Parker is the resident named for this Doomsday Spider-Man universe.",
            "The world is destroyed. Source: Avengers: Doomsday, the Wikipedia Doomsday plot, and the MCU Wiki note that this number is not Earth-96283.",
        ),
        "e1438" to listOf(
            "Earth-1438 is Tony Stark's Earth in the Doomsday record. The MCU Wiki lists it as home to Tony Stark and Stark Solutions. The variant is not the Earth-616 Stark. The named resident is that Tony Stark variant. Stark Solutions is the published name attached to this Earth.",
            "The Earth is destroyed in an incursion. A Stark Solutions craft escapes. Wikipedia's Doomsday plot says a spacecraft carries a version of Stark who escaped that incursion, and the craft later lands on Battleworld. The escaping craft is the only survivor the published plot names from that incursion. Stark Solutions is the organization the MCU Wiki attaches to this Earth.",
            "The world is destroyed. Source: Avengers: Doomsday, the Wikipedia Doomsday plot, and the MCU Wiki list of alternate universes.",
        ),
        "e96283" to listOf(
            "Earth-96283 is the Raimi Spider-Man universe of organic webbing. Named residents are Peter Parker, Otto Octavius, and Norman Osborn. The number is a wiki designation marked mentioned. It is not spoken in No Way Home. The MCU Wiki keeps this entry separate from the Doomsday Spider-Man universe Earth-1127.",
            "No Way Home pulls this continuity across into the MCU crossing. The published Doomsday plot later says only three universes remain after the Earth-1127 war: Earth-10005, Earth-828, and Earth-616. No scene in the checked sources names Earth-96283 as destroyed on its own. The destroyed status follows that later collapse.",
            "The world is destroyed with that collapse. Source: Spider-Man: No Way Home, the MCU Wiki list of alternate universes, and the Wikipedia Doomsday plot.",
        ),
        "e120703" to listOf(
            "Earth-120703 is the Webb Amazing Spider-Man continuity. Named residents are Peter Parker, Max Dillon as Electro, and Curt Connors. The MCU Wiki marks the number as mentioned, not as a spoken on-screen designation. The wiki number is used because it is published.",
            "No Way Home pulls this continuity into the MCU crossing, with Electro among the visitors. The published Doomsday collapse leaves three universes: Earth-10005, Earth-828, and Earth-616. No separate destruction scene names Earth-120703. Electro and Curt Connors are the other residents the wiki list names beside Peter Parker. The MCU Wiki marks Earth-120703 as mentioned beside No Way Home, and the published Doomsday remainder is the later record used for the destroyed status.",
            "The world is destroyed with that collapse. Source: Spider-Man: No Way Home, the MCU Wiki list of alternate universes, and the Wikipedia Doomsday plot.",
        ),
        "e688" to listOf(
            "Earth-688 is the Venom universe of Eddie Brock. The MCU Wiki lists it as the Lethal Protector Venom Universe. Wikipedia notes that Across the Spider-Verse uses Earth-688. Named residents are Eddie Brock and Venom. The wiki places this universe beside the No Way Home crossings.",
            "No further residents are named on the wiki list used here. The published Doomsday plot says that after the Earth-1127 war only Earth-10005, Earth-828, and Earth-616 remain. No Venom scene in the Doomsday sources names a separate ending for this Earth. Across the Spider-Verse is the Wikipedia note that uses the Earth-688 number for this Venom universe.",
            "The world is destroyed with that collapse. Source: the Venom films, the MCU Wiki list of alternate universes, and the Wikipedia Multiverse note.",
        ),
        "e121698" to listOf(
            "Earth-121698 is the 2005 Fantastic Four film continuity. The MCU Wiki lists it as the Void-Analyzing Fantastic Four Universe. Named residents are Reed Richards and Johnny Storm as the Human Torch. The Fantastic Four formed in 2004 on this Earth. This is not Earth-828 and not Earth-838.",
            "Deadpool and Wolverine sends members of this team to the Void. The MCU Wiki places the universe on that film's list. The published Doomsday remainder later leaves three universes. This Earth stays distinct from the First Steps Earth. Johnny Storm is the Human Torch named beside Reed Richards on the 2005 Fantastic Four record.",
            "The world is destroyed with that collapse. Source: the 2005 Fantastic Four films, Deadpool and Wolverine, and the MCU Wiki list of alternate universes.",
        ),
        "e617" to listOf(
            "Earth-617 is Defender Strange's reality. Wikipedia lists the number from Sam Raimi's commentary on Multiverse of Madness, not as an on-screen number. Named residents are Defender Strange and America Chavez. The film opens with that Strange and America Chavez in the Gap Junction.",
            "Defender Strange helps America, then dies. The number is recorded because Raimi's commentary is published, and the number is not spoken on screen. America Chavez leaves the Gap Junction after Defender Strange dies, and the film continues on other Earths. The published Doomsday remainder later leaves three universes. The film opens in the Gap Junction with Defender Strange and America Chavez, and Raimi's commentary is the published source for the Earth-617 number.",
            "The world is destroyed with that later collapse. Source: Multiverse of Madness and the Wikipedia Multiverse note on Raimi's commentary.",
        ),
        "utopia" to listOf(
            "The Utopian Parallel is America Chavez and her mothers' home. No Earth number is given on screen. The MCU Wiki lists it as the Utopian Parallel and names America Chavez. Multiverse of Madness treats this as her home reality. No further residents are named on the wiki list.",
            "The film shows America leaving that home and later crossing other realities with Defender Strange and with the Earth-616 Strange. No Earth number is published for the home. The published Doomsday remainder later leaves three universes. America Chavez is the only resident the wiki list names for the Utopian Parallel.",
            "The world is destroyed under that collapse. Source: Doctor Strange in the Multiverse of Madness and the MCU Wiki list of alternate universes.",
        ),
        "darkhold" to listOf(
            "This unnumbered reality is a Strange who dreamwalked with the Darkhold. The MCU Wiki lists a Variant Killer Strange Universe whose Strange reads the Darkhold until his reality destabilizes. Earth-838's Strange caused a separate incursion. Neither ruined world is given an Earth number on the wiki list.",
            "Multiverse of Madness shows the ruined incursion world. The named resident is Sinister Strange. This ruined Earth is separate from the Earth-838 Illuminati incursion. The wiki name for the ruined Strange is the Variant Killer Strange Universe. The published Doomsday remainder later leaves three universes. The wiki name is the Variant Killer Strange Universe, and Earth-838's Strange is recorded as the cause of a separate incursion.",
            "The world is destroyed. Source: Doctor Strange in the Multiverse of Madness and the MCU Wiki list of alternate universes.",
        ),
        "paint" to listOf(
            "The Paint World is an unnumbered transit reality in Multiverse of Madness. The MCU Wiki describes terrain that is a mix of liquid paint. No residents are named. No Earth number is published for this crossing.",
            "Strange and America fall through this universe during the multiverse flight. Wikipedia describes the pair crashing through about twenty universes. The transit is brief. The pair do not stay, and no local population is recorded. Liquid paint is the only terrain the wiki list records for this transit, and no local population is named. Wikipedia describes Strange and America crashing through about twenty universes, and the wiki list gives no Earth number for the Paint World.",
            "The world is destroyed with the later collapse. Source: the Multiverse of Madness transit, the MCU Wiki list, and the Wikipedia Multiverse note.",
        ),
        "comicworld" to listOf(
            "The Comic Book World is an unnumbered two-dimensional reality drawn like comic pages. The MCU Wiki lists it as a two-dimensional animated world resembling comic book pages. No Earth number and no named residents are published.",
            "Strange and America cross it during the multiverse fall in Multiverse of Madness. Wikipedia describes that fall through about twenty universes. The page-world is a crossing only. The sources name no residents and no Earth number. The comic-page look is the only description the wiki list gives this crossing. The wiki list describes a two-dimensional animated world resembling comic book pages, with no Earth number and no named residents.",
            "The world is destroyed with the later collapse. Source: the Multiverse of Madness transit and the MCU Wiki list of alternate universes.",
        ),
        "e1130" to listOf(
            "Earth-1130 is the New York 2012 branch from the Time Heist. The MCU Wiki lists it as the New York Time Heist Universe. Named residents are 2012 Loki and the Avengers time-heist team. The branch opens when the Avengers return to the Battle of New York.",
            "Loki's escape with the Tesseract is the nexus the TVA hunts. Wikipedia's Loki season 1 note says the TVA prunes branched timelines, and Loki's 2012 escape creates the variant the series follows. The 2012 Loki is the variant whose Tesseract escape the TVA hunts after the Battle of New York. Wikipedia's Loki season 1 note says the TVA prunes branched timelines, and the 2012 Tesseract escape is the nexus that creates the variant the series follows.",
            "The branch is pruned. Source: Avengers: Endgame, Loki, the Wikipedia Loki note, and the MCU Wiki list of alternate universes.",
        ),
        "heist2014" to listOf(
            "This unnumbered branch is the 2014 Time Heist. The MCU Wiki lists it as the Cosmic Time Heist Universe with no Earth number. Black Widow, Hawkeye, Nebula, and War Machine travel to Morag and Vormir in 2014. Named residents include 2014 Thanos, Nebula, and Gamora.",
            "The Avengers take the Power and Soul Stones on this branch, and a 2014 Thanos follows them forward into the main fight. The branch stays unnumbered because the wiki list gives no Earth number. Morag holds the Power Stone and Vormir holds the Soul Stone in the published Endgame account. The prune follows the TVA practice of closing branched timelines.",
            "The branch is pruned. Source: Avengers: Endgame and the MCU Wiki list of alternate universes.",
        ),
        "stevebranch" to listOf(
            "This unnumbered Endgame branch is Steve Rogers' married life with Peggy Carter. The MCU Wiki lists it as Steve Rogers' Married Life Universe with no Earth number. Named residents are Steve Rogers and Peggy Carter. Steve stays with Peggy after returning the stones.",
            "Wikipedia's Doomsday plot says Steve Rogers and Peggy Carter from Earth-616 were moved by a version of Loki to Earth-828 to escape the TVA. No Earth number is published for the married-life branch. Peggy Carter is the resident named with Steve Rogers on the married-life branch. The MCU Wiki lists Steve Rogers' Married Life Universe with no Earth number, and the Wikipedia Doomsday plot later moves Steve and Peggy to Earth-828.",
            "The branch is pruned. Source: Avengers: Endgame, Avengers: Doomsday, the Wikipedia Doomsday plot, and the MCU Wiki list.",
        ),
        "e62171" to listOf(
            "Earth-62171 is Sylvie's branched reality. The MCU Wiki lists it as the Goddess of Mischief Universe. A young female Loki learns her heritage and takes the name Sylvie. The named resident is Sylvie Laufeydottir.",
            "The TVA hunts her as a variant across branched timelines. She later kills He Who Remains at the Citadel at the End of Time. Wikipedia's Loki season 1 note records that death. Sylvie's childhood branch is the published start of the Goddess of Mischief reality. Sylvie Laufeydottir is the name the young Loki takes on this branched reality. The MCU Wiki names this the Goddess of Mischief Universe, and Wikipedia's Loki season 1 note records that Sylvie kills He Who Remains at the Citadel.",
            "The branch is pruned. Source: Loki season 1, the Wikipedia Loki note, and the MCU Wiki list of alternate universes.",
        ),
        "e1247" to listOf(
            "Earth-1247 is Cyclist Loki's universe. The MCU Wiki lists Loki L1247 as pruned by the TVA. The named resident is Cyclist Loki. The variant is one of the numbered Lokis shown in the Void setup of Loki season 1, episode The Variant.",
            "No further nexus event is published beyond that prune. The Void is where pruned variants are sent. The Void setup of Loki 1.02, The Variant, shows the numbered Lokis after the TVA has already pruned them. Loki L1247 is the prune label the MCU Wiki records for Cyclist Loki. The numbered Lokis appear in that Void setup only after the prune.",
            "The branch is pruned. Source: Loki 1.02, The Variant, and the MCU Wiki list of alternate universes.",
        ),
        "void" to listOf(
            "The Void is an unnumbered barren dimension at the end of time. Wikipedia describes it as the place where pruned individuals and objects are sent. No Earth number is assigned. Named residents include Alioth, Classic Loki, Kid Loki, Boastful Loki, Alligator Loki, and Cassandra Nova.",
            "Alioth consumes what arrives. Loki season 1 sends pruned variants there. Deadpool and Wolverine uses the Void and Cassandra Nova, and recruits pruned figures including Elektra and Blade for the resistance. Classic Loki, Kid Loki, Boastful Loki, and Alligator Loki are the variants the season 1 Void scenes name. Wikipedia describes the Void as a barren dimension at the end of time where pruned individuals and objects are sent.",
            "The Void remains pruned ground, not a numbered Earth. Source: Loki season 1, Deadpool and Wolverine, and the Wikipedia Multiverse note.",
        ),
        "citadel" to listOf(
            "The Citadel at the End of Time is unnumbered. He Who Remains rules here until Sylvie kills him. Named residents are He Who Remains, Loki, Sylvie, and Miss Minutes. Wikipedia's Loki season 1 note records that He Who Remains is killed by Sylvie.",
            "In season 2 the Citadel lies in ruins. The MCU Wiki says Loki returns to the End of Time as the remnants crumble and takes He Who Remains' throne. The Temporal Loom is the machine that failed before that return. Miss Minutes is named with He Who Remains, Loki, and Sylvie at the Citadel.",
            "The Citadel is destroyed. Source: the Loki season 1 and season 2 finales, the Wikipedia Loki note, and the MCU Wiki Citadel page.",
        ),
        "loom" to listOf(
            "The Temporal Loom is unnumbered. It weaves raw time and fails under the branches. Ouroboros is the TVA engineer who explains the machine. Named residents include Loki, Ouroboros, Victor Timely, and Sylvie. When the Loom fails, Mobius and Ouroboros are placed in lives on Earth.",
            "Loki becomes the tree holding the timelines. Wikipedia's Multiverse note says Loki season 2 depicts the multiverse as Yggdrasil. The published Doomsday plot says Thor and Rogers find that Loki dead with the World Heart removed, and Doom takes the World Heart. Victor Timely is named with Loki, Ouroboros, and Sylvie while the Loom fails.",
            "The Loom and the living tree are destroyed. Source: Loki season 2, the Wikipedia Multiverse note, and the published Doomsday plot.",
        ),
        "e3311987" to listOf(
            "Earth-3311987 is a branched 1982. The MCU Wiki lists it under Loki season 2. Sylvie arrives through He Who Remains' TemPad and lives quietly until the TVA finds her. The named resident is Sylvie. The branch opens after the Citadel and the Loom failure send variants into other years.",
            "Sylvie uses He Who Remains' TemPad to reach this 1982 branch and lives quietly there until the TVA finds her. The MCU Wiki places Earth-3311987 under Loki season 2. No further nexus event is published beyond that arrival and the TVA hunt.",
            "The published Doomsday remainder later leaves only Earth-10005, Earth-828, and Earth-616. This branched 1982 is lost with that later collapse. Source: Loki season 2 and the MCU Wiki list of alternate universes.",
        ),
        "mobiuslife" to listOf(
            "This unnumbered Loki season 2 branch is Don's real life. The MCU Wiki lists Don's Real Life Universe with no Earth number. When the Loom fails, Mobius is dropped into his life on Earth as Don. The named resident is Mobius M. Mobius, living as Don.",
            "Loki 2.05, Science/Fiction, is the cited episode. The branch stays unnumbered because the wiki list gives no Earth number. No further residents are named. Don's life is the Earth identity the Loom failure drops Mobius into. The published Doomsday remainder later leaves three universes. Loki 2.05, Science/Fiction, is the cited episode, and the Loom explosion is the published cause that places Mobius in Don's life.",
            "The branch is destroyed with that later collapse. Source: Loki 2.05, Science/Fiction, and the MCU Wiki list of alternate universes.",
        ),
        "oblife" to listOf(
            "This unnumbered Loki season 2 branch is Ouroboros's life on Earth. The MCU Wiki lists A.D. Doug's Real Life Universe with no Earth number. When the Loom fails, Ouroboros is placed in that life as A.D. Doug. The named resident is Ouroboros, living as A.D.",
            "The cited episodes are Loki 2.05 and 2.06. The branch stays unnumbered because the wiki list gives no Earth number. No further nexus is published for this life. The published Doomsday remainder later leaves three universes. The wiki name for this branch is A.D. Doug's Real Life Universe. When the Loom fails, Ouroboros is placed in that Earth life as A.D. Doug.",
            "The branch is destroyed with that later collapse. Source: Loki 2.05 and 2.06 and the MCU Wiki list of alternate universes.",
        ),
        "noor" to listOf(
            "Noor is an unnumbered dimension, not a numbered Earth. Wikipedia's Ms. Marvel note says the Clandestines claim to be Djinn exiled from the Noor dimension. The MCU Wiki lists Noor as the dimension where the Clandestines originate. Named residents include Kamala Khan, Najma, Kamran, and the Clandestines.",
            "Kamala Khan herself is an Earth-616 character. No Earth number is published. The Doomsday sources checked do not name Noor, so this dimension is not closed on the remainder used for numbered MCU worlds. Najma and Kamran are named with the Clandestines. Wikipedia's Ms. Marvel note says the Clandestines claim to be Djinn exiled from Noor, and Kamala Khan herself remains an Earth-616 character.",
            "Noor stays active. Source: Ms. Marvel, the Wikipedia Ms. Marvel note, and the MCU Wiki Noor Dimension page.",
        ),
        "marvels" to listOf(
            "This unnumbered reality is the adjacent world at the end of The Marvels. Wikipedia records that Monica Rambeau is stranded in a reality where Maria Rambeau is Binary and Hank McCoy is Beast. The MCU Wiki lists it as the X-Men Ally Binary Universe with no Earth number.",
            "Named residents are Monica Rambeau, Maria Rambeau as Binary, and Hank McCoy as Beast. Beast greets Monica in that adjacent reality, according to the Wikipedia Multiverse note. The published Doomsday remainder later leaves three universes. Beast greets Monica Rambeau in the adjacent reality where Maria Rambeau is Binary. Wikipedia records that Beast greets Monica in the adjacent reality where Maria Rambeau is Binary, and the MCU Wiki lists the X-Men Ally Binary Universe.",
            "The world is destroyed under that collapse. Source: The Marvels, the Wikipedia Multiverse note, and the MCU Wiki list.",
        ),
        "oldlogan" to listOf(
            "This unnumbered reality is the Old Man Logan universe visited in Deadpool and Wolverine. The MCU Wiki lists the Old Man Logan Universe with no Earth number. The named resident is Old Man Logan. The wiki describes it as the reality where an elderly Wolverine resides.",
            "Deadpool visits Wolverine realities while the TVA hunts a replacement anchor being. No further events are published for this visit. The published Doomsday remainder later leaves three universes. The TVA hunt for a replacement anchor being is why Deadpool moves between Wolverine realities. The MCU Wiki describes this as the reality where an elderly Wolverine resides, and Deadpool visits it while the TVA hunts a replacement anchor being.",
            "The world is destroyed under that collapse. Source: Deadpool and Wolverine and the MCU Wiki list of alternate universes.",
        ),
        "e701306" to listOf(
            "Earth-701306 is Elektra's reality. The MCU Wiki lists it as the Forgotten Elektra Universe. Wikipedia notes the comics designation Earth-701306. The named resident is Elektra Natchios. The source films are the Daredevil and Elektra pictures.",
            "She is pruned and sent to the Void, then recruited for the Void resistance in Deadpool and Wolverine. The comics designation and the wiki universe name both point to the same Elektra reality. The wiki name for Elektra's reality is the Forgotten Elektra Universe. Wikipedia notes the comics designation Earth-701306, and Deadpool and Wolverine shows Elektra with the Void resistance after the prune.",
            "The branch is pruned. Source: the Daredevil and Elektra films, Deadpool and Wolverine, the Wikipedia Multiverse note, and the MCU Wiki list.",
        ),
        "e26320" to listOf(
            "Earth-26320 is Blade's reality. The MCU Wiki lists it as the Universe Defender Blade Universe. The named resident is Eric Brooks, Blade. The source films are the Blade pictures. The wiki number is published for the Deadpool and Wolverine list.",
            "He is pruned to the Void and fights with the resistance in Deadpool and Wolverine. No further residents are named. Blade's Void fight is the published Deadpool and Wolverine appearance after the prune. The wiki name for Blade's reality is the Universe Defender Blade Universe. The MCU Wiki names this the Universe Defender Blade Universe, and Deadpool and Wolverine shows Blade fighting with the Void resistance after the prune.",
            "The branch is pruned. Source: the Blade films, Deadpool and Wolverine, and the MCU Wiki list of alternate universes.",
        ),
        "e66345" to listOf(
            "Earth-66345 is Kid Deadpool's numbered variant reality. The MCU Wiki lists the Kid Deadpool Universe. Most Deadpool Corps worlds on that list have no number. This one does. The named resident is Kid Deadpool.",
            "Deadpool and Wolverine shows the variant among the Deadpool Corps. The published Doomsday plot says only three universes remain, so this numbered world is lost with the collapse. No separate battle is published for Kid Deadpool. Kid Deadpool is the resident named on this numbered Deadpool variant. Most Deadpool Corps worlds on the MCU Wiki list have no number, and the Wikipedia Doomsday plot says only three universes remain after the later collapse.",
            "The world is destroyed. Source: Deadpool and Wolverine, the MCU Wiki list, and the Wikipedia Doomsday plot.",
        ),
        "e82111" to listOf(
            "Earth-82111 is the What If reality where Peggy Carter takes the serum. The MCU Wiki lists it as the Super Soldier Peggy Carter Universe. Named residents are Captain Carter and Steve Rogers in the Hydra Stomper. The nexus is that serum choice.",
            "A Captain Carter also sits on the Earth-838 Illuminati. That is a different Carter and a different reality. Steve Rogers pilots the Hydra Stomper on this What If Earth. The published Doomsday remainder later leaves three universes. Steve Rogers pilots the Hydra Stomper after Peggy Carter takes the serum. The MCU Wiki names this the Super Soldier Peggy Carter Universe, and the Earth-838 Illuminati Captain Carter is recorded as a different Carter.",
            "The world is destroyed under that collapse. Source: What If...? and the MCU Wiki list of alternate universes.",
        ),
        "e21818" to listOf(
            "Earth-21818 is the Ravager T'Challa Universe from What If...?. The MCU Wiki records that Yondu outsourced Ego's abduction to Kraglin Obfonteri and Taserface. They took young T'Challa from Wakanda instead of Peter Quill. Named residents are Star-Lord T'Challa and Yondu.",
            "T'Challa grew up among the Ravagers and became Star-Lord. The published list says his benevolent nature helped reform the syndicate into a force that protected the universe from intergalactic threats. After T'Challa redeemed Thanos, the Collector took Thanos's place as a ruthless kingpin. The episode is What If... T'Challa Became a Star-Lord?.",
            "T'Challa reforms the Ravagers and later redeems Thanos, after which the Collector takes Thanos's place. The later Doomsday remainder leaves only Earth-10005, Earth-828, and Earth-616, and this What If world is lost with that collapse. Source: What If...? and the MCU Wiki list of alternate universes.",
        ),
        "e89521" to listOf(
            "Earth-89521 is the What If zombie outbreak. The MCU Wiki lists it as the Zombie Outbreak Universe. A Quantum Realm infection spreads across this Earth and turns the Avengers into the threat the survivors have to face. Named residents include the zombie Avengers, Spider-Man, and Shang-Chi. Marvel Zombies continues the same infected reality after the What If episode.",
            "No cure is published in the checked sources. Spider-Man and Shang-Chi are named among the people still standing while the zombie Avengers carry the outbreak. Marvel Zombies keeps that infected Earth open rather than closing it inside the What If episode. The later Doomsday remainder leaves only Earth-10005, Earth-828, and Earth-616.",
            "This outbreak Earth is lost with that collapse. Source: What If...?, Marvel Zombies, and the MCU Wiki list of alternate universes.",
        ),
        "e51825" to listOf(
            "Earth-51825 is the Avengers Assassinated Universe from What If...? 1.03. Hope van Dyne becomes a S.H.I.E.L.D. agent and is killed on duty. Named residents are Hank Pym as Yellowjacket and Loki. The MCU Wiki lists this reality under that name.",
            "A grieving Hank Pym begins a campaign of revenge against Nick Fury and the planned Avengers Initiative. He kills Iron Man, Thor, Hawkeye, Hulk, and Black Widow in secret. Thor's murder draws Loki's attention. Fury then forms an alliance with Loki to uncover and defeat Pym. The episode is What If... The World Lost Its Mightiest Heroes?.",
            "Fury's alliance with Loki ends Pym's campaign against the planned Avengers. The later Doomsday remainder leaves only Earth-10005, Earth-828, and Earth-616, and this world is lost with that collapse. Source: What If...? 1.03 and the MCU Wiki list of alternate universes.",
        ),
        "e91233" to listOf(
            "Earth-91233 is What If 1.04. The MCU Wiki lists it as the Corrupted Doctor Strange Universe. Named residents are Doctor Strange Supreme and Christine Palmer. Christine dies. Strange Supreme breaks his universe trying to undo her death.",
            "The episode is What If... Doctor Strange Lost His Heart Instead of His Hands?. Christine Palmer's death is the nexus. Strange Supreme's attempt to reverse that death is what breaks the universe. The Watcher later uses that Strange after the universe is already broken.",
            "The later Doomsday remainder leaves only three universes, and this broken world is lost with that collapse. Named residents remain Doctor Strange Supreme and Christine Palmer. The world is destroyed under that collapse. Source: What If...? 1.04 and the MCU Wiki list of alternate universes.",
        ),
        "e29929" to listOf(
            "Earth-29929 is the What If reality of episode 1.08, published as What If... Ultron Won?. The MCU Wiki lists it as the Age of Ultron Universe. Named residents are Infinity Ultron and the Watcher. This is the branch where Ultron's victory is not stopped on Earth, and the Watcher is the observer named beside that victory.",
            "Ultron takes the Mind Stone and destroys Earth. After that destruction he fights the Watcher across the multiverse. The published What If ending of this world is that destruction, followed by the fight with the Watcher. The first-season episode is the source for that victory, and the MCU Wiki keeps the Age of Ultron name on this numbered Earth.",
            "The world is destroyed. No later restoration of this Earth is recorded in the checked sources. Source: What If...? 1.08 and the MCU Wiki list of alternate universes.",
        ),
        "e32938" to listOf(
            "Earth-32938 is Killmonger's War Universe from What If...? 1.06. Named residents are Erik Killmonger and Tony Stark. Killmonger uncovers a Ten Rings plot to assassinate Stark and saves him from the kidnapping attempt.",
            "Stark returns the favor by helping Killmonger build weaponized drones fueled by stolen vibranium. Killmonger kills his cousin T'Challa when T'Challa is lured to that vibranium, and he kills James Rhodes at the same meeting. He then manipulates America and Wakanda into war. The episode is What If... Killmonger Rescued Tony Stark?.",
            "Killmonger's war between America and Wakanda is the published end of that episode. The later Doomsday remainder leaves only Earth-10005, Earth-828, and Earth-616, and this What If world is lost with that collapse. Source: What If...? 1.06 and the MCU Wiki list of alternate universes.",
        ),
        "e72124" to listOf(
            "Earth-72124 is What If 1.07. The MCU Wiki lists it as the Party Prince Thor Universe. Named residents are Thor and Frigga. Odin returns Loki to the Frost Giants. Thor grows up a party prince.",
            "Odin's return of Loki to the Frost Giants is the nexus. Frigga remains while Thor grows up in Asgard without Loki and becomes a party prince. The later Doomsday remainder leaves only three universes, and this world is lost with that collapse.",
            "Thor and Frigga remain the named residents of that Asgard. Odin returns Loki to the Frost Giants, and Thor grows up there as a party prince. The world is destroyed under that collapse. Source: What If...? 1.07 and the MCU Wiki list of alternate universes.",
        ),
        "e625" to listOf(
            "Earth-625 is the What If reality of Nebula Joined the Nova Corps. Ronan the Accuser kills Thanos and Gamora and leaves Nebula in space. Irani Rael and the Nova Corps rescue her. Named residents are Nebula and the Nova Corps.",
            "Nebula joins the Nova Corps and becomes a dedicated corpsman. The published list says she saves Xandar from enemies known and unknown. Ronan's attack forces Nova Prime to close the Planetary Shield around Xandar, and Nebula later works to keep that shield from falling. The episode is What If... Nebula Joined the Nova Corps?.",
            "Nebula keeps the Xandar shield from falling after Ronan's attack. The later Doomsday remainder leaves only Earth-10005, Earth-828, and Earth-616, and this world is lost with that collapse. Source: What If...? season 2 and the MCU Wiki Earth-625 page.",
        ),
        "e43166" to listOf(
            "Earth-43166 is the Tesseract-Powered Kahhori Universe from What If...? 2.06. The Tesseract falls to Earth during the Destruction of Asgard and imbues a lake in the Haudenosaunee Confederacy with its energy. The named resident is Kahhori.",
            "A young Mohawk woman named Kahhori falls into the lake and acquires supernatural powers. She uses those powers to drive Spanish conquistadores out of her village. The published residents also include Wáhta and the conquistador Rodrigo Gonzolo. The episode is What If... Kahhori Reshaped the World?.",
            "Kahhori drives the conquistadores from her village after the Tesseract lake gives her those powers. The MCU Wiki cites Avengers: Doomsday for the destroyed status, and the published remainder later leaves only three universes. Source: What If...? 2.06 and the MCU Wiki list of alternate universes.",
        ),
        "battleworld" to listOf(
            "MCU Battleworld is unnumbered. Wikipedia records that Doctor Doom forms it from the remnants of the multiverse, particularly Earth-616 and Earth-828, at the end of Avengers: Doomsday. Named residents include God Emperor Doom, Reed Richards, Sue Storm, Steve Rogers as Nomad, and Tony Stark of Earth-1438.",
            "Doom constructs a new world and rules as God Emperor. A Stark Solutions craft from Earth-1438 later lands there. Comic Battleworld is a separate reality, Earth-15513. No MCU Earth number is published for this world. Steve Rogers is named as Nomad among the Battleworld residents with God Emperor Doom. Wikipedia's Doomsday plot says Doom constructs a new world and rules as God Emperor, and no MCU Earth number is published for that Battleworld.",
            "Battleworld remains as the world that stands after the collision. Source: the Avengers: Doomsday ending and the Wikipedia Multiverse note.",
        ),
        "e-trn414" to listOf(
            "Earth-TRN414 is a Marvel Database temporary number for the post-Days of Future Past films. TRN means Temporary Reality Number. On screen, Deadpool and Wolverine calls that franchise Earth-10005. The number is a database label, not an on-screen MCU designation.",
            "The named residents are the revised-timeline X-Men. This label does not replace the Earth-10005 MCU record. Both names are published. The published Doomsday fate of the franchise Earth is destruction after Doom turns the cannon on that world. Temporary Reality Number is the published meaning of the TRN label. TRN means Temporary Reality Number, and Deadpool and Wolverine uses Earth-10005 on screen for the same franchise.",
            "The world is destroyed with that Doomsday fate. Source: the Marvel Database Earth-TRN414 page and the Deadpool and Wolverine on-screen name Earth-10005.",
        ),
        "c616" to listOf(
            "Comics Earth-616 is the prime Marvel Comics reality, separate from the MCU reality of the same number. Marvel Database lists the official name Earth-616 and the status Existing. Named residents include the Avengers, Fantastic Four, X-Men, and Spider-Man. Daredevils number 7 named the number.",
            "Secret Wars 2015 ends as Earth-616 and Earth-1610 collide and both Earths are destroyed. Doom then builds Battleworld. The comics Earth is later restored. The database status Existing reflects that restored continuity. The MCU Earth-616 is a different reality. The restored comics continuity is why the database still lists Existing after Secret Wars. Daredevils number 7 named the comics number, and the Marvel Database status Existing reflects the restored comics continuity after Secret Wars.",
            "The comics Earth stays active after the restoration. Source: Marvel Comics, the Marvel Database Earth-616 page, and the Wikipedia Secret Wars note.",
        ),
        "c1610" to listOf(
            "Earth-1610 is the Ultimate Universe. Marvel Database lists Ultimate Spider-Man number 1 as the first appearance of that line, published in September 2000. Named residents include Miles Morales, the Maker, and the Ultimates. After Peter Parker's death, Miles Morales surfaces as the new Spider-Man of this Earth.",
            "The Maker learns of the incursions and prepares for the final collision between Earth-1610 and comics Earth-616. Wikipedia's Secret Wars plot says the two Earths collide and both are destroyed. Marvel Database records that Earth-1610 is destroyed in that final incursion. Miles Morales stows away and later reaches the world that follows Battleworld.",
            "The Ultimate Earth is destroyed in that incursion. Source: Ultimate Spider-Man, Secret Wars 2015, the Marvel Database Earth-1610 page, and the Wikipedia Secret Wars plot.",
        ),
        "c65" to listOf(
            "Earth-65 is the Spider-Gwen Earth. Marvel Database lists it as the home of Spider-Gwen and gives the status Existing. The first appearance is Edge of Spider-Verse number 2, published in September 2014. Named residents are Gwen Stacy as Ghost-Spider and George Stacy. On this Earth Gwen Stacy is bitten by the radioactive spider instead of Peter Parker.",
            "The Marvel Database history says Peter Parker turns himself into the Lizard, dies, and Gwen is incriminated for that death and becomes a fugitive. George Stacy remains named beside Gwen. Ghost-Spider describes the world as low-super, without the regular invasions of other Marvel Earths. This comics Earth is separate from the MCU numbered worlds.",
            "The Earth stays active. Marvel Database still lists the status Existing. Source: Edge of Spider-Verse number 2 and the Marvel Database Earth-65 page.",
        ),
        "c928" to listOf(
            "Earth-928 is Marvel 2099, a possible future of the comics line set in 2099 A.D. Marvel Database lists Spider-Man 2099 number 1 as the first appearance and gives the status Destroyed. Named residents are Miguel O'Hara as Spider-Man 2099 and Doom 2099. O'Hara becomes a guardian of Nueva York while opposing Alchemax.",
            "The published history places megacorporations such as Alchemax and Stark-Fujikawa over that future, with the Public Eye as their police. A man claiming to be Doctor Doom later takes Latveria and then the presidency of the United States. The Spider-Verse film designation Earth-928B is a separate label and is not this comics reality.",
            "The Earth is destroyed on the Marvel Database status. Source: Spider-Man 2099 number 1 and the Marvel Database Earth-928 page.",
        ),
        "c311" to listOf(
            "Earth-311 is Marvel 1602, an offshoot in which Marvel heroes awaken in the historical setting of 1602. Marvel Database lists Neil Gaiman and Andy Kubert as creators, Marvel 1602 number 1 as the first appearance, and the status Existing. Named residents include Sir Nicholas Fury, Peter Parquagh as the Spider, and Virginia Dare.",
            "The published history places Elizabeth I, James VI of Scotland, and William Shakespeare beside those heroes. Mutants are called witchbreed and are hunted by the Church and by James. The Watcher describes a season of heroes arriving early. Virginia Dare is named as the first English child born in America on this Earth.",
            "The Earth stays active on the Marvel Database status Existing. Source: Marvel 1602 number 1 and the Marvel Database Earth-311 page.",
        ),
        "c15513" to listOf(
            "Earth-15513 is comics Battleworld, Doom's patchwork planet after the multiverse dies. Marvel Database names the reality Earth-15513. Named residents include God Emperor Doom, Doctor Strange, the Thor Corps, and Sheriff Strange.",
            "Wikipedia's Secret Wars plot says Doom, Strange, and Molecule Man confront the Beyonders, and Battleworld is assembled from remnants. Battleworld is later unmade when Reed rebuilds the multiverse. MCU Battleworld is a separate unnumbered reality. Sheriff Strange and the Thor Corps are named among the residents of Doom's patchwork planet. Wikipedia's Secret Wars plot says Battleworld is assembled from remnants, and Reed later rebuilds the multiverse when that patchwork world is unmade.",
            "The patchwork world is destroyed when it is unmade. Source: Secret Wars 2015, the Marvel Database Earth-15513 page, and the Wikipedia Secret Wars plot.",
        ),
        "c4290001" to listOf(
            "Earth-4290001 is the Great Society Earth. Marvel Database lists New Avengers volume 3 number 16 as the first appearance. The Great Society forms after the Archetypes of Justice fall to the Xeno-Geneticists, and the Society is lifted up as the savior of that world. Named residents include Sun God, Doctor Spectrum, and the rest of the Great Society.",
            "The Society fends off earlier incursions, including a fight with the Mapmakers. The next incursion is with comics Earth-616. The Great Society meets the Illuminati and refuses a quiet bargain. Namor then destroys Earth-4290001 with the antimatter system so the collision with Earth-616 does not take both worlds.",
            "The Earth is destroyed in that incursion. Source: New Avengers volume 3, Time Runs Out, and the Marvel Database Earth-4290001 page.",
        ),
    )

    private val REPORTS_BM = mapOf(
        "e616" to listOf(
            "Earth-616 ialah realiti utama MCU. Doctor Strange in the Multiverse of Madness menamakan dunia ini Earth-616 di skrin. Penduduk dalam rekod ialah Avengers, New Avengers, dan Steve Rogers. Ini Bumi MCU perdana, berasingan daripada Bumi komik yang memakai nombor sama.",
            "Rekod Doomsday yang diterbitkan menyatakan dunia yang tinggal menyempit sehingga hanya Earth-10005, Earth-828, dan Earth-616 yang tinggal. Perlanggaran terakhir ialah Earth-616 lawan Earth-828. Doctor Doom kemudian membina Battleworld daripada runtuhan realiti itu. Nota Multiverse Wikipedia dan plot Doomsday yang diterbitkan merekodkan pengakhiran itu.",
            "Dunia ini musnah dalam perlanggaran itu. Dunia baharu Doom dibina daripada sisa Earth-616 dan Earth-828. Sumber: MCU, dinamakan dalam Multiverse of Madness, dengan pengakhiran diambil daripada plot Doomsday yang diterbitkan. Penduduk yang dinamakan kekal Avengers, New Avengers, dan Steve Rogers sehingga perlanggaran terakhir itu.",
        ),
        "e199999" to listOf(
            "Earth-199999 ialah nombor lama Buku Panduan Rasmi Marvel Comics untuk MCU. Wikipedia merekodkan bahawa komik menamakan MCU sebagai Earth-199999, dan di skrin sejak Multiverse of Madness realiti yang sama ialah Earth-616. Ini bukan dunia Fantastic Four yang berasingan dan bukan garis masa perdana kedua.",
            "Penduduknya sama dengan rekod Earth-616 MCU: Avengers, New Avengers, dan Steve Rogers. Kedua-dua nombor diterbitkan, jadi kedua-dua nama kekal pada garis masa. Tiada peristiwa nexus berasingan direkodkan untuk alias buku panduan.",
            "Dunia ini hilang bersama Earth-616 apabila Doomsday berakhir dan dua alam terakhir berlanggar. Alias buku panduan itu tidak menamakan dunia Fantastic Four yang berasingan. Sumber: Buku Panduan Rasmi Marvel Comics, dan nota Multiverse Wikipedia bahawa kedua-dua nombor menamakan realiti MCU yang sama. Nombor lama itu kekal kerana Buku Panduan Rasmi Marvel Comics menerbitkannya untuk MCU yang sama.",
        ),
        "e838" to listOf(
            "Earth-838 ialah realiti Illuminati daripada Doctor Strange in the Multiverse of Madness. Penduduk yang dinamakan termasuk Illuminati, Kapten Carter, Mister Fantastic, Profesor X, dan Black Bolt. Ini bukan Earth-828 dan bukan filem Fantastic Four 2005. Kapten Carter Illuminati ini bukan Kapten Carter What If Earth-82111.",
            "Strange dan America Chavez ditangkap oleh Illuminati di Bumi ini. Strange mereka menyebabkan inkursi. Nota Multiverse Wikipedia merekodkan tangkapan itu. Wiki MCU menyenaraikan status Dimusnahkan dan memetik Avengers: Doomsday. Peristiwa Illuminati ialah tangkapan Multiverse of Madness, bukan perlanggaran First Steps.",
            "Dunia ini musnah. Wiki MCU menyenaraikan status Dimusnahkan dan memetik Avengers: Doomsday untuk realiti Illuminati ini. Sumber: Multiverse of Madness, nota Multiverse Wikipedia, dan halaman wiki MCU Earth-838. Kapten Carter, Mister Fantastic, Profesor X, dan Black Bolt duduk bersama Illuminati itu.",
        ),
        "e828" to listOf(
            "Earth-828 ialah Bumi Fantastic Four dan Doctor Doom dalam The Fantastic Four: First Steps. Penduduk yang dinamakan ialah Reed Richards, Sue Storm, Johnny Storm, Ben Grimm, dan Victor von Doom. Realiti ini berasingan daripada Earth-838 dan filem Fantastic Four 2005.",
            "Plot Doomsday yang diterbitkan meninggalkan Earth-828 antara dunia terakhir, bersama Earth-10005 dan Earth-616. Perlanggaran terakhir ialah dengan Earth-616. Wiki MCU menyenaraikan status Dimusnahkan dan memetik Avengers: Doomsday. Doom kemudian membina Battleworld daripada sisa realiti yang berlanggar. Reed Richards, Sue Storm, Johnny Storm, dan Ben Grimm berdiri bersama Victor von Doom di Bumi First Steps ini.",
            "Dunia ini musnah selepas perlanggaran itu. Sumber: The Fantastic Four: First Steps, Avengers: Doomsday, dan halaman wiki MCU Earth-828. Reed Richards, Sue Storm, Johnny Storm, dan Ben Grimm berdiri bersama Victor von Doom di Bumi First Steps ini.",
        ),
        "e10005" to listOf(
            "Earth-10005 ialah kesinambungan X-Men Fox yang digunakan di skrin dalam Deadpool and Wolverine. Penduduk yang dinamakan termasuk Wolverine, Deadpool, Cyclops, Magneto, Profesor X, dan Beast. Deadpool and Wolverine kebanyakannya berlatarkan Bumi ini dan Void. Nombor Marvel Database Earth-TRN414 ialah label berasingan untuk francais yang sama dan tidak menggantikan nama di skrin.",
            "Plot Doomsday yang diterbitkan merekodkan perang dengan Earth-1127. Earth-10005 terselamat dengan memusnahkan Earth-1127. Doom kemudian memusingkan meriam Earth-10005 ke dunia ini dan memusnahkannya. Selepas perang itu plot menyatakan hanya Earth-10005, Earth-828, dan Earth-616 tinggal, sebelum dunia ini hilang.",
            "Dunia ini musnah selepas Doom memusingkan meriam itu. Wiki MCU menyenaraikan status Dimusnahkan untuk kesinambungan X-Men Fox ini. Sumber: filem X-Men Fox, Deadpool and Wolverine, Avengers: Doomsday, dan halaman wiki MCU Earth-10005.",
        ),
        "e1127" to listOf(
            "Earth-1127 ialah alam Spider-Man Doomsday yang dilindungi oleh satu versi Peter Parker. Wiki MCU mengekalkan Earth-96283 sebagai entri Sarang Organik yang berasingan. Penduduk yang dinamakan ialah Peter Parker. Nombor Raimi dan nombor Doomsday ini bukan alam yang sama.",
            "Earth-1127 berperang dengan Earth-10005. Magneto meledakkan bom antijirim dan memusnahkan alam Parker. Plot Doomsday di Wikipedia merekodkan kemusnahan itu. Senarai wiki MCU menyatakan Earth-1127 berlanggar dengan Earth-10005. Sumber Doomsday menamakan Earth-1127 untuk alam Parker. Wiki MCU mengekalkan alam Spider-Man Raimi bersarang organik pada nombor berasingan Earth-96283. Senarai wiki MCU merekodkan bahawa Earth-1127 berlanggar dengan Earth-10005, manakala plot Doomsday Wikipedia menamakan Magneto dan bom antijirim sebagai punca kemusnahan.",
            "Dunia ini musnah. Sumber: Avengers: Doomsday, plot Doomsday Wikipedia, dan nota wiki MCU bahawa nombor ini bukan Earth-96283.",
        ),
        "e1438" to listOf(
            "Earth-1438 ialah Bumi Tony Stark dalam rekod Doomsday. Wiki MCU menyenaraikannya sebagai rumah Tony Stark dan Stark Solutions. Varian ini bukan Stark Earth-616. Penduduk yang dinamakan ialah varian Tony Stark itu. Stark Solutions ialah nama diterbitkan yang dilekatkan pada Bumi ini.",
            "Bumi itu dimusnahkan dalam inkursi. Sebuah kapal Stark Solutions terlepas. Plot Doomsday di Wikipedia menyatakan sebuah kapal membawa versi Stark yang terlepas daripada inkursi itu, dan kapal itu kemudian mendarat di Battleworld. Kapal yang terlepas ialah satu-satunya yang terselamat yang plot diterbitkan namakan daripada inkursi itu. Senarai wiki MCU menamakan Stark Solutions sebagai organisasi diterbitkan di Bumi ini, dan plot Wikipedia menamakan kapal yang terlepas sebagai yang terselamat yang kemudian sampai ke Battleworld.",
            "Dunia ini musnah. Sumber: Avengers: Doomsday, plot Doomsday Wikipedia, dan senarai alam alternatif wiki MCU.",
        ),
        "e96283" to listOf(
            "Earth-96283 ialah alam Spider-Man Raimi bersarang organik. Penduduk yang dinamakan ialah Peter Parker, Otto Octavius, dan Norman Osborn. Nombor itu ialah penamaan wiki yang ditanda disebut. Ia tidak disebut dalam No Way Home. Wiki MCU mengekalkan entri ini berasingan daripada alam Spider-Man Doomsday Earth-1127.",
            "No Way Home menarik kesinambungan ini ke lintasan MCU. Plot Doomsday yang diterbitkan kemudian menyatakan hanya tiga alam tinggal selepas perang Earth-1127: Earth-10005, Earth-828, dan Earth-616. Tiada babak dalam sumber yang disemak menamakan Earth-96283 sebagai musnah dengan sendirinya. Status musnah mengikuti keruntuhan kemudian itu.",
            "Dunia ini musnah bersama keruntuhan itu. Peter Parker, Otto Octavius, dan Norman Osborn kekal sebagai penduduk yang dinamakan pada alam Raimi ini. Sumber: Spider-Man: No Way Home, senarai alam alternatif wiki MCU, dan plot Doomsday Wikipedia.",
        ),
        "e120703" to listOf(
            "Earth-120703 ialah kesinambungan Amazing Spider-Man Webb. Penduduk yang dinamakan ialah Peter Parker, Max Dillon sebagai Electro, dan Curt Connors. Wiki MCU menanda nombor itu sebagai disebut, bukan sebagai penamaan yang diucapkan di skrin. Nombor wiki digunakan kerana ia diterbitkan.",
            "No Way Home menarik kesinambungan ini ke lintasan MCU, dengan Electro antara pelawat. Keruntuhan Doomsday yang diterbitkan meninggalkan tiga alam: Earth-10005, Earth-828, dan Earth-616. Tiada babak kemusnahan berasingan menamakan Earth-120703. Electro dan Curt Connors ialah penduduk lain yang senarai wiki namakan di sisi Peter Parker. Wiki MCU menanda Earth-120703 sebagai disebut di sisi No Way Home, dan baki Doomsday yang diterbitkan ialah rekod kemudian yang digunakan untuk status musnah.",
            "Dunia ini musnah bersama keruntuhan itu. Sumber: Spider-Man: No Way Home, senarai alam alternatif wiki MCU, dan plot Doomsday Wikipedia.",
        ),
        "e688" to listOf(
            "Earth-688 ialah alam Venom Eddie Brock. Wiki MCU menyenaraikannya sebagai Lethal Protector Venom Universe. Wikipedia menyatakan Across the Spider-Verse menggunakan Earth-688. Penduduk yang dinamakan ialah Eddie Brock dan Venom. Wiki meletakkan alam ini di sisi lintasan No Way Home.",
            "Tiada penduduk lanjut dinamakan dalam senarai wiki yang digunakan di sini. Plot Doomsday yang diterbitkan menyatakan selepas perang Earth-1127 hanya Earth-10005, Earth-828, dan Earth-616 tinggal. Tiada babak Venom dalam sumber Doomsday menamakan pengakhiran berasingan untuk Bumi ini. Across the Spider-Verse ialah nota Wikipedia yang menggunakan nombor Earth-688 untuk alam Venom ini. Wikipedia menyatakan Across the Spider-Verse menggunakan Earth-688, dan wiki MCU meletakkan Lethal Protector Venom Universe di sisi lintasan No Way Home.",
            "Dunia ini musnah bersama keruntuhan itu. Sumber: filem Venom, senarai alam alternatif wiki MCU, dan nota Multiverse Wikipedia.",
        ),
        "e121698" to listOf(
            "Earth-121698 ialah kesinambungan filem Fantastic Four 2005. Wiki MCU menyenaraikannya sebagai Void-Analyzing Fantastic Four Universe. Penduduk yang dinamakan ialah Reed Richards dan Johnny Storm sebagai Human Torch. Fantastic Four terbentuk pada 2004 di Bumi ini. Ini bukan Earth-828 dan bukan Earth-838.",
            "Deadpool and Wolverine menghantar ahli pasukan ini ke Void. Wiki MCU meletakkan alam itu dalam senarai filem tersebut. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Bumi ini kekal berbeza daripada Bumi First Steps. Johnny Storm ialah Human Torch yang dinamakan di sisi Reed Richards pada rekod Fantastic Four 2005. Wiki MCU menamakan ini Void-Analyzing Fantastic Four Universe, dan Deadpool and Wolverine menghantar ahli pasukan ini ke Void.",
            "Dunia ini musnah bersama keruntuhan itu. Sumber: filem Fantastic Four 2005, Deadpool and Wolverine, dan senarai alam alternatif wiki MCU.",
        ),
        "e617" to listOf(
            "Earth-617 ialah realiti Defender Strange. Wikipedia menyenaraikan nombor itu daripada ulasan Sam Raimi untuk Multiverse of Madness, bukan sebagai nombor di skrin. Penduduk yang dinamakan ialah Defender Strange dan America Chavez. Filem dibuka dengan Strange itu dan America Chavez di Gap Junction.",
            "Defender Strange membantu America, kemudian mati. Nombor itu direkodkan kerana ulasan Raimi diterbitkan, dan nombor itu tidak diucapkan di skrin. America Chavez meninggalkan Gap Junction selepas Defender Strange mati, dan filem diteruskan di Bumi lain. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Filem dibuka di Gap Junction dengan Defender Strange dan America Chavez, dan ulasan Raimi ialah sumber diterbitkan untuk nombor Earth-617.",
            "Dunia ini musnah bersama keruntuhan kemudian itu. Sumber: Multiverse of Madness dan nota Multiverse Wikipedia tentang ulasan Raimi.",
        ),
        "utopia" to listOf(
            "Utopian Parallel ialah rumah America Chavez dan ibunya. Tiada nombor Bumi diberikan di skrin. Wiki MCU menyenaraikannya sebagai Utopian Parallel dan menamakan America Chavez. Multiverse of Madness menganggap ini realiti rumahnya. Tiada penduduk lain dinamakan dalam senarai wiki.",
            "Filem menunjukkan America meninggalkan rumah itu dan kemudian melintasi realiti lain bersama Defender Strange dan Strange Earth-616. Tiada nombor Bumi diterbitkan untuk rumah itu. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. America Chavez ialah satu-satunya penduduk yang senarai wiki namakan untuk Utopian Parallel. Wiki MCU menyenaraikan Utopian Parallel sebagai rumah America Chavez dan keluarganya, dan tiada nombor Bumi diterbitkan untuk rumah itu.",
            "Dunia ini musnah di bawah keruntuhan itu. Sumber: Doctor Strange in the Multiverse of Madness dan senarai alam alternatif wiki MCU.",
        ),
        "darkhold" to listOf(
            "Realiti tidak bernombor ini ialah Strange yang dreamwalk dengan Darkhold. Wiki MCU menyenaraikan Variant Killer Strange Universe yang Strange-nya membaca Darkhold sehingga realitinya tidak stabil. Strange Earth-838 menyebabkan inkursi yang berasingan. Kedua-dua dunia yang musnah itu tidak diberi nombor Bumi dalam senarai wiki.",
            "Multiverse of Madness menunjukkan dunia inkursi yang runtuh. Penduduk yang dinamakan ialah Sinister Strange. Bumi runtuh ini berasingan daripada inkursi Illuminati Earth-838. Nama wiki untuk Strange yang runtuh ialah Variant Killer Strange Universe. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Nama wiki ialah Variant Killer Strange Universe, dan Strange Earth-838 direkodkan sebagai punca inkursi yang berasingan.",
            "Dunia ini musnah. Sumber: Doctor Strange in the Multiverse of Madness dan senarai alam alternatif wiki MCU. Strange yang membaca Darkhold itu merosakkan realitinya sendiri, berasingan daripada inkursi Strange Earth-838.",
        ),
        "paint" to listOf(
            "Paint World ialah realiti transit tidak bernombor dalam Multiverse of Madness. Wiki MCU menggambarkan rupabumi yang merupakan campuran cat cecair. Tiada penduduk dinamakan. Tiada nombor Bumi diterbitkan untuk lintasan ini.",
            "Strange dan America jatuh melalui alam ini semasa penerbangan multiverse. Wikipedia menggambarkan pasangan itu terhempas melalui kira-kira dua puluh alam. Transit itu singkat. Pasangan itu tidak tinggal, dan tiada penduduk tempatan direkodkan. Cat cecair ialah satu-satunya rupabumi yang senarai wiki rekodkan untuk transit ini, dan tiada penduduk tempatan dinamakan. Wikipedia menggambarkan Strange dan America terhempas melalui kira-kira dua puluh alam, dan senarai wiki tidak memberi nombor Bumi untuk Paint World.",
            "Dunia ini musnah bersama keruntuhan kemudian. Sumber: transit Multiverse of Madness, senarai wiki MCU, dan nota Multiverse Wikipedia. Strange dan America hanya melalui dunia cat cecair itu dan tidak tinggal di sana.",
        ),
        "comicworld" to listOf(
            "Comic Book World ialah realiti dua dimensi tidak bernombor yang dilukis seperti halaman komik. Wiki MCU menyenaraikannya sebagai dunia animasi dua dimensi yang menyerupai halaman buku komik. Tiada nombor Bumi dan tiada penduduk dinamakan diterbitkan.",
            "Strange dan America melintasinya semasa kejatuhan multiverse dalam Multiverse of Madness. Wikipedia menggambarkan kejatuhan itu melalui kira-kira dua puluh alam. Alam halaman itu lintasan sahaja. Sumber tidak menamakan penduduk dan tiada nombor Bumi. Rupa halaman komik ialah satu-satunya huraian yang senarai wiki berikan untuk lintasan ini. Senarai wiki menggambarkan dunia animasi dua dimensi yang menyerupai halaman buku komik, tanpa nombor Bumi dan tanpa penduduk dinamakan.",
            "Dunia ini musnah bersama keruntuhan kemudian. Sumber: transit Multiverse of Madness dan senarai alam alternatif wiki MCU. Strange dan America hanya melalui dunia halaman komik itu semasa kejatuhan multiverse.",
        ),
        "e1130" to listOf(
            "Earth-1130 ialah cabang New York 2012 daripada Rompakan Masa. Wiki MCU menyenaraikannya sebagai New York Time Heist Universe. Penduduk yang dinamakan ialah Loki 2012 dan pasukan rompakan masa Avengers. Cabang dibuka apabila Avengers kembali ke Pertempuran New York.",
            "Pelarian Loki dengan Tesseract ialah nexus yang diburu PVM. Nota musim 1 Loki di Wikipedia menyatakan PVM memangkas garis masa bercabang, dan pelarian Loki 2012 mencipta varian yang diikuti siri itu. Loki 2012 ialah varian yang pelarian Tesseractnya diburu PVM selepas Pertempuran New York. Nota musim 1 Loki di Wikipedia menyatakan PVM memangkas garis masa bercabang, dan pelarian Tesseract 2012 ialah nexus yang mencipta varian yang diikuti siri itu.",
            "Cabang ini dipangkas. Sumber: Avengers: Endgame, Loki, nota Loki Wikipedia, dan senarai alam alternatif wiki MCU.",
        ),
        "heist2014" to listOf(
            "Cabang tidak bernombor ini ialah Rompakan Masa 2014. Wiki MCU menyenaraikannya sebagai Cosmic Time Heist Universe tanpa nombor Bumi. Black Widow, Hawkeye, Nebula, dan War Machine pergi ke Morag dan Vormir pada 2014. Penduduk yang dinamakan termasuk Thanos 2014, Nebula, dan Gamora.",
            "Avengers mengambil Batu Kuasa dan Batu Jiwa pada cabang ini, dan Thanos 2014 mengikuti mereka ke pertarungan utama. Cabang kekal tidak bernombor kerana senarai wiki tidak memberi nombor Bumi. Morag memegang Batu Kuasa dan Vormir memegang Batu Jiwa dalam akaun Endgame yang diterbitkan. Pangkasan mengikuti amalan PVM menutup garis masa bercabang. Black Widow, Hawkeye, Nebula, dan War Machine pergi ke Morag dan Vormir pada 2014, dan Thanos 2014 mengikuti mereka ke pertarungan utama.",
            "Cabang ini dipangkas. Sumber: Avengers: Endgame dan senarai alam alternatif wiki MCU.",
        ),
        "stevebranch" to listOf(
            "Cabang Endgame tidak bernombor ini ialah hidup berkahwin Steve Rogers dengan Peggy Carter. Wiki MCU menyenaraikannya sebagai Steve Rogers' Married Life Universe tanpa nombor Bumi. Penduduk yang dinamakan ialah Steve Rogers dan Peggy Carter. Steve tinggal bersama Peggy selepas memulangkan batu.",
            "Plot Doomsday di Wikipedia menyatakan Steve Rogers dan Peggy Carter dari Earth-616 dipindahkan oleh satu versi Loki ke Earth-828 untuk lari daripada PVM. Tiada nombor Bumi diterbitkan untuk cabang hidup berkahwin itu. Peggy Carter ialah penduduk yang dinamakan bersama Steve Rogers pada cabang hidup berkahwin. Wiki MCU menyenaraikan Steve Rogers' Married Life Universe tanpa nombor Bumi, dan plot Doomsday Wikipedia kemudian memindahkan Steve dan Peggy ke Earth-828.",
            "Cabang ini dipangkas. Sumber: Avengers: Endgame, Avengers: Doomsday, plot Doomsday Wikipedia, dan senarai wiki MCU.",
        ),
        "e62171" to listOf(
            "Earth-62171 ialah realiti bercabang Sylvie. Wiki MCU menyenaraikannya sebagai Goddess of Mischief Universe. Loki perempuan muda mengetahui warisannya dan mengambil nama Sylvie. Penduduk yang dinamakan ialah Sylvie Laufeydottir.",
            "PVM memburunya sebagai varian merentas garis masa bercabang. Dia kemudian membunuh He Who Remains di Kota Hujung Masa. Nota musim 1 Loki di Wikipedia merekodkan kematian itu. Cabang zaman kanak-kanak Sylvie ialah permulaan diterbitkan realiti Goddess of Mischief. Sylvie Laufeydottir ialah nama yang Loki muda ambil pada realiti bercabang ini. Wiki MCU menamakan ini Goddess of Mischief Universe, dan nota musim 1 Loki di Wikipedia merekodkan bahawa Sylvie membunuh He Who Remains di Kota Hujung Masa.",
            "Cabang ini dipangkas. Sumber: Loki musim 1, nota Loki Wikipedia, dan senarai alam alternatif wiki MCU.",
        ),
        "e1247" to listOf(
            "Earth-1247 ialah alam Loki berbasikal. Wiki MCU menyenaraikan Loki L1247 sebagai dipangkas oleh PVM. Penduduk yang dinamakan ialah Loki berbasikal. Varian itu salah satu Loki bernombor yang ditunjukkan dalam persediaan Void Loki musim 1, episod The Variant.",
            "Tiada peristiwa nexus lanjut diterbitkan selain pangkasan itu. Void ialah tempat varian yang dipangkas dihantar. Persediaan Void menunjukkan Loki bernombor selepas PVM telah memangkas mereka. Loki L1247 ialah label pangkasan yang wiki MCU rekodkan untuk Loki berbasikal. Persediaan Void Loki 1.02 menunjukkan Loki bernombor selepas pangkasan PVM, dan wiki MCU merekodkan Loki L1247 sebagai Loki berbasikal yang dipangkas itu.",
            "Cabang ini dipangkas. Loki berbasikal kekal sebagai penduduk yang dinamakan pada label pangkasan Loki L1247. Sumber: Loki 1.02, The Variant, dan senarai alam alternatif wiki MCU.",
        ),
        "void" to listOf(
            "Void ialah dimensi tandus tidak bernombor di hujung masa. Wikipedia menggambarkannya sebagai tempat orang dan objek yang dipangkas dihantar. Tiada nombor Bumi diberikan. Penduduk yang dinamakan termasuk Alioth, Classic Loki, Kid Loki, Boastful Loki, Alligator Loki, dan Cassandra Nova.",
            "Alioth memakan apa yang tiba. Loki musim 1 menghantar varian yang dipangkas ke sana. Deadpool and Wolverine menggunakan Void dan Cassandra Nova, dan merekrut tokoh yang dipangkas termasuk Elektra dan Blade untuk penentangan. Classic Loki, Kid Loki, Boastful Loki, dan Alligator Loki ialah varian yang dinamakan dalam babak Void musim 1. Wikipedia menggambarkan Void sebagai dimensi tandus di hujung masa tempat orang dan objek yang dipangkas dihantar.",
            "Void kekal sebagai tanah yang dipangkas, bukan Bumi bernombor. Sumber: Loki musim 1, Deadpool and Wolverine, dan nota Multiverse Wikipedia.",
        ),
        "citadel" to listOf(
            "Kota Hujung Masa tidak bernombor. He Who Remains memerintah di sini sehingga Sylvie membunuhnya. Penduduk yang dinamakan ialah He Who Remains, Loki, Sylvie, dan Miss Minutes. Nota musim 1 Loki di Wikipedia merekodkan bahawa He Who Remains dibunuh oleh Sylvie.",
            "Dalam musim 2 Kota itu runtuh. Wiki MCU menyatakan Loki kembali ke Hujung Masa apabila sisa runtuh dan mengambil takhta He Who Remains. Alat Tenun Temporal ialah mesin yang gagal sebelum kepulangan itu. Miss Minutes dinamakan bersama He Who Remains, Loki, dan Sylvie di Kota itu. Nota musim 1 Loki di Wikipedia merekodkan bahawa He Who Remains dibunuh oleh Sylvie, dan wiki MCU menyatakan Loki kemudian mengambil takhta itu apabila sisa Kota runtuh.",
            "Kota itu musnah. Sumber: final musim 1 dan musim 2 Loki, nota Loki Wikipedia, dan halaman Kota wiki MCU.",
        ),
        "loom" to listOf(
            "Alat Tenun Temporal tidak bernombor. Ia menenun masa mentah dan gagal di bawah cabang. Ouroboros ialah jurutera PVM yang menerangkan mesin itu. Penduduk yang dinamakan termasuk Loki, Ouroboros, Victor Timely, dan Sylvie. Apabila Alat Tenun gagal, Mobius dan Ouroboros diletakkan dalam hidup di Bumi.",
            "Loki menjadi pokok yang memegang garis masa. Nota Multiverse Wikipedia menyatakan Loki musim 2 menggambarkan multiverse sebagai Yggdrasil. Plot Doomsday yang diterbitkan menyatakan Thor dan Rogers menemui Loki itu mati dengan World Heart dikeluarkan, dan Doom mengambil World Heart. Victor Timely dinamakan bersama Loki, Ouroboros, dan Sylvie semasa Alat Tenun gagal. Ouroboros ialah jurutera PVM yang menerangkan Alat Tenun, dan plot Doomsday Wikipedia menyatakan Thor dan Rogers menemui Loki pokok hidup itu mati dengan World Heart dikeluarkan.",
            "Alat Tenun dan pokok hidup itu musnah. Sumber: Loki musim 2, nota Multiverse Wikipedia, dan plot Doomsday yang diterbitkan.",
        ),
        "e3311987" to listOf(
            "Earth-3311987 ialah cabang 1982. Wiki MCU menyenaraikannya di bawah Loki musim 2. Sylvie tiba melalui TemPad He Who Remains dan hidup biasa sehingga PVM menemuinya. Penduduk yang dinamakan ialah Sylvie.",
            "Tiada peristiwa nexus lanjut diterbitkan selain ketibaan itu dan buruan PVM. TemPad yang digunakan untuk ketibaan itu ialah peranti He Who Remains. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Tahun bercabang pada rekod ini ialah 1982, dan Sylvie hidup biasa di sana sehingga PVM menemuinya. Wiki MCU meletakkan Earth-3311987 di bawah Loki musim 2, dan Sylvie tiba melalui TemPad He Who Remains sebelum PVM menemuinya.",
            "Cabang ini musnah bersama keruntuhan kemudian itu. Sumber: Loki musim 2 dan senarai alam alternatif wiki MCU. Sylvie tiba melalui TemPad He Who Remains dan hidup biasa di tahun 1982 sehingga PVM menemuinya.",
        ),
        "mobiuslife" to listOf(
            "Cabang Loki musim 2 tidak bernombor ini ialah hidup sebenar Don. Wiki MCU menyenaraikan Don's Real Life Universe tanpa nombor Bumi. Apabila Alat Tenun gagal, Mobius jatuh ke hidupnya di Bumi sebagai Don. Penduduk yang dinamakan ialah Mobius M. Mobius, hidup sebagai Don.",
            "Loki 2.05, Science/Fiction, ialah episod yang dipetik. Cabang kekal tidak bernombor kerana senarai wiki tidak memberi nombor Bumi. Tiada penduduk lanjut dinamakan. Hidup Don ialah identiti Bumi yang kegagalan Alat Tenun menjatuhkan Mobius ke dalamnya. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Loki 2.05, Science/Fiction, ialah episod yang dipetik, dan letupan Alat Tenun ialah punca diterbitkan yang meletakkan Mobius dalam hidup Don.",
            "Cabang ini musnah bersama keruntuhan kemudian itu. Sumber: Loki 2.05, Science/Fiction, dan senarai alam alternatif wiki MCU.",
        ),
        "oblife" to listOf(
            "Cabang Loki musim 2 tidak bernombor ini ialah hidup Ouroboros di Bumi. Wiki MCU menyenaraikan A.D. Doug's Real Life Universe tanpa nombor Bumi. Apabila Alat Tenun gagal, Ouroboros diletakkan dalam hidup itu sebagai A.D. Doug. Penduduk yang dinamakan ialah Ouroboros, hidup sebagai A.D.",
            "Episod yang dipetik ialah Loki 2.05 dan 2.06. Cabang kekal tidak bernombor kerana senarai wiki tidak memberi nombor Bumi. Tiada nexus lanjut diterbitkan untuk hidup ini. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Nama wiki untuk cabang ini ialah A.D. Doug's Real Life Universe.",
            "Cabang ini musnah bersama keruntuhan kemudian itu. Ouroboros, hidup sebagai A.D. Doug, ialah penduduk yang dinamakan pada cabang tidak bernombor ini. Sumber: Loki 2.05 dan 2.06 dan senarai alam alternatif wiki MCU.",
        ),
        "noor" to listOf(
            "Noor ialah dimensi tidak bernombor, bukan Bumi bernombor. Nota Ms. Marvel di Wikipedia menyatakan Clandestine mendakwa mereka Djinn yang dibuang dari dimensi Noor. Wiki MCU menyenaraikan Noor sebagai dimensi asal Clandestine. Penduduk yang dinamakan termasuk Kamala Khan, Najma, Kamran, dan Clandestine.",
            "Kamala Khan sendiri ialah watak Earth-616. Tiada nombor Bumi diterbitkan. Sumber Doomsday yang disemak tidak menamakan Noor, jadi dimensi ini tidak ditutup pada baki yang digunakan untuk dunia MCU bernombor. Najma dan Kamran dinamakan bersama Clandestine. Nota Ms. Marvel di Wikipedia menyatakan Clandestine mendakwa mereka Djinn yang dibuang dari Noor, dan Kamala Khan sendiri kekal sebagai watak Earth-616.",
            "Noor kekal aktif. Sumber: Ms. Marvel, nota Ms. Marvel Wikipedia, dan halaman Dimensi Noor wiki MCU. Kamala Khan sendiri kekal watak Earth-616, manakala Clandestines berasal dari dimensi Noor.",
        ),
        "marvels" to listOf(
            "Realiti tidak bernombor ini ialah dunia bersebelahan pada akhir The Marvels. Wikipedia merekodkan bahawa Monica Rambeau terperangkap di realiti apabila Maria Rambeau ialah Binary dan Hank McCoy ialah Beast. Wiki MCU menyenaraikannya sebagai X-Men Ally Binary Universe tanpa nombor Bumi.",
            "Penduduk yang dinamakan ialah Monica Rambeau, Maria Rambeau sebagai Binary, dan Hank McCoy sebagai Beast. Beast menyambut Monica di realiti bersebelahan itu, menurut nota Multiverse Wikipedia. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Beast menyambut Monica Rambeau di realiti bersebelahan apabila Maria Rambeau ialah Binary. Wikipedia merekodkan bahawa Beast menyambut Monica di realiti bersebelahan apabila Maria Rambeau ialah Binary, dan wiki MCU menyenaraikan X-Men Ally Binary Universe.",
            "Dunia ini musnah di bawah keruntuhan itu. Sumber: The Marvels, nota Multiverse Wikipedia, dan senarai wiki MCU.",
        ),
        "oldlogan" to listOf(
            "Realiti tidak bernombor ini ialah alam Old Man Logan yang dilawati dalam Deadpool and Wolverine. Wiki MCU menyenaraikan Old Man Logan Universe tanpa nombor Bumi. Penduduk yang dinamakan ialah Old Man Logan. Wiki menggambarkannya sebagai realiti tempat Wolverine tua tinggal.",
            "Deadpool melawat realiti Wolverine sementara PVM memburu makhluk sauh ganti. Tiada peristiwa lanjut diterbitkan untuk lawatan ini. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Buruan PVM terhadap makhluk sauh ganti ialah sebab Deadpool bergerak antara realiti Wolverine. Wiki MCU menggambarkannya sebagai realiti tempat Wolverine tua tinggal, dan Deadpool melawatnya sementara PVM memburu makhluk sauh ganti.",
            "Dunia ini musnah di bawah keruntuhan itu. Sumber: Deadpool and Wolverine dan senarai alam alternatif wiki MCU. Deadpool melawat realiti Wolverine tua itu ketika PVM memburu makhluk sauh ganti.",
        ),
        "e701306" to listOf(
            "Earth-701306 ialah realiti Elektra. Wiki MCU menyenaraikannya sebagai Forgotten Elektra Universe. Wikipedia menyatakan penamaan komik Earth-701306. Penduduk yang dinamakan ialah Elektra Natchios. Filem sumber ialah filem Daredevil dan Elektra.",
            "Dia dipangkas dan dihantar ke Void, kemudian direkrut untuk penentangan Void dalam Deadpool and Wolverine. Penamaan komik dan nama alam wiki kedua-duanya menunjuk kepada realiti Elektra yang sama. Nama wiki untuk realiti Elektra ialah Forgotten Elektra Universe. Wikipedia menyatakan penamaan komik Earth-701306, dan Deadpool and Wolverine menunjukkan Elektra bersama penentangan Void selepas pangkasan.",
            "Cabang ini dipangkas. Elektra Natchios kekal sebagai penduduk yang dinamakan pada realiti Forgotten Elektra itu. Sumber: filem Daredevil dan Elektra, Deadpool and Wolverine, nota Multiverse Wikipedia, dan senarai wiki MCU. Elektra dipangkas ke Void lalu menyertai tentangan Void dalam Deadpool and Wolverine.",
        ),
        "e26320" to listOf(
            "Earth-26320 ialah realiti Blade. Wiki MCU menyenaraikannya sebagai Universe Defender Blade Universe. Penduduk yang dinamakan ialah Eric Brooks, Blade. Filem sumber ialah filem Blade. Nombor wiki diterbitkan untuk senarai Deadpool and Wolverine.",
            "Dia dipangkas ke Void dan bertarung bersama penentangan dalam Deadpool and Wolverine. Tiada penduduk lanjut dinamakan. Pertarungan Void Blade ialah penampilan Deadpool and Wolverine yang diterbitkan selepas pangkasan. Nama wiki untuk realiti Blade ialah Universe Defender Blade Universe. Wiki MCU menamakan ini Universe Defender Blade Universe, dan Deadpool and Wolverine menunjukkan Blade bertarung bersama penentangan Void selepas pangkasan.",
            "Cabang ini dipangkas. Eric Brooks, Blade, kekal sebagai penduduk yang dinamakan pada realiti Universe Defender itu. Sumber: filem Blade, Deadpool and Wolverine, dan senarai alam alternatif wiki MCU. Blade dipangkas ke Void dan bertarung bersama tentangan dalam Deadpool and Wolverine.",
        ),
        "e66345" to listOf(
            "Earth-66345 ialah realiti varian Deadpool kanak-kanak yang bernombor. Wiki MCU menyenaraikan Kid Deadpool Universe. Kebanyakan dunia Deadpool Corps dalam senarai itu tiada nombor. Yang ini ada. Penduduk yang dinamakan ialah Kid Deadpool.",
            "Deadpool and Wolverine menunjukkan varian itu antara Deadpool Corps. Plot Doomsday yang diterbitkan menyatakan hanya tiga alam tinggal, jadi dunia bernombor ini hilang bersama keruntuhan. Tiada pertempuran berasingan diterbitkan untuk Kid Deadpool. Kid Deadpool ialah penduduk yang dinamakan pada varian Deadpool bernombor ini. Kebanyakan dunia Deadpool Corps dalam senarai wiki MCU tiada nombor, dan plot Doomsday Wikipedia menyatakan hanya tiga alam tinggal selepas keruntuhan kemudian.",
            "Dunia ini musnah. Sumber: Deadpool and Wolverine, senarai wiki MCU, dan plot Doomsday Wikipedia. Kid Deadpool muncul antara Deadpool Corps dalam Deadpool and Wolverine.",
        ),
        "e82111" to listOf(
            "Earth-82111 ialah realiti What If apabila Peggy Carter mengambil serum. Wiki MCU menyenaraikannya sebagai Super Soldier Peggy Carter Universe. Penduduk yang dinamakan ialah Kapten Carter dan Steve Rogers dalam Hydra Stomper. Nexus ialah pilihan serum itu.",
            "Seorang Kapten Carter juga duduk dalam Illuminati Earth-838. Itu Carter yang berbeza dan realiti yang berbeza. Steve Rogers memandu Hydra Stomper di Bumi What If ini. Baki Doomsday yang diterbitkan kemudian meninggalkan tiga alam. Steve Rogers memandu Hydra Stomper selepas Peggy Carter mengambil serum. Wiki MCU menamakan ini Super Soldier Peggy Carter Universe, dan Kapten Carter Illuminati Earth-838 direkodkan sebagai Carter yang berbeza.",
            "Dunia ini musnah di bawah keruntuhan itu. Sumber: What If...? dan senarai alam alternatif wiki MCU. Peggy Carter mengambil serum itu, dan Steve Rogers memandu Hydra Stomper di Bumi What If ini.",
        ),
        "e21818" to listOf(
            "Earth-21818 ialah Ravager T'Challa Universe daripada What If...?. Wiki MCU merekodkan bahawa Yondu menyerahkan penculikan Ego kepada Kraglin Obfonteri dan Taserface. Mereka membawa T'Challa muda dari Wakanda, bukan Peter Quill. Penduduk yang dinamakan ialah Star-Lord T'Challa dan Yondu.",
            "T'Challa membesar antara Ravagers dan menjadi Star-Lord. Senarai yang diterbitkan menyatakan sifat baiknya membantu mengubah sindiket itu menjadi kuasa yang melindungi alam daripada ancaman antara galaksi. Selepas T'Challa menebus Thanos, Collector mengambil tempat Thanos sebagai raja jenayah yang ditakuti. Episod itu ialah What If... T'Challa Became a Star-Lord?.",
            "T'Challa membentuk semula Ravagers dan kemudian menebus Thanos, lalu Collector mengambil tempat Thanos. Baki Doomsday kemudian meninggalkan hanya Earth-10005, Earth-828, dan Earth-616, dan dunia What If ini hilang bersama keruntuhan itu. Sumber: What If...? dan senarai alam alternatif wiki MCU.",
        ),
        "e89521" to listOf(
            "Earth-89521 ialah wabak zombi What If. Wiki MCU menyenaraikannya sebagai Zombie Outbreak Universe. Penduduk yang dinamakan termasuk Avengers zombi, Spider-Man, dan Shang-Chi. Marvel Zombies meneruskan realiti itu. Jangkitan Alam Kuantum merebak di Bumi ini.",
            "Tiada penawar diterbitkan. Shang-Chi dan Spider-Man antara yang terselamat di sisi Avengers zombi. Marvel Zombies meneruskan wabak selepas jangkitan Alam Kuantum merebak. Baki Doomsday kemudian meninggalkan hanya tiga alam, dan Bumi wabak ini hilang bersama keruntuhan itu.",
            "Avengers zombi, Spider-Man, dan Shang-Chi kekal sebagai penduduk yang dinamakan pada wabak itu. Marvel Zombies meneruskan Bumi yang dijangkiti itu selepas episod What If. Jangkitan Alam Kuantum merebak merentas Bumi ini. Dunia ini musnah di bawah keruntuhan itu. Sumber: What If...?, Marvel Zombies, dan senarai alam alternatif wiki MCU.",
        ),
        "e51825" to listOf(
            "Earth-51825 ialah Avengers Assassinated Universe daripada What If...? 1.03. Hope van Dyne menjadi ejen S.H.I.E.L.D. dan terbunuh semasa bertugas. Penduduk yang dinamakan ialah Hank Pym sebagai Yellowjacket dan Loki. Wiki MCU menyenaraikan realiti ini dengan nama itu.",
            "Hank Pym yang berdukacita memulakan kempen dendam terhadap Nick Fury dan Avengers Initiative yang dirancang. Dia membunuh Iron Man, Thor, Hawkeye, Hulk, dan Black Widow secara rahsia. Pembunuhan Thor menarik perhatian Loki. Fury kemudian bersekutu dengan Loki untuk mendedahkan dan mengalahkan Pym. Episod itu ialah What If... The World Lost Its Mightiest Heroes?.",
            "Pakatan Fury dengan Loki menamatkan kempen Pym terhadap Avengers yang dirancang. Baki Doomsday kemudian meninggalkan hanya Earth-10005, Earth-828, dan Earth-616, dan dunia ini hilang bersama keruntuhan itu. Sumber: What If...? 1.03 dan senarai alam alternatif wiki MCU.",
        ),
        "e91233" to listOf(
            "Earth-91233 ialah What If 1.04. Wiki MCU menyenaraikannya sebagai Corrupted Doctor Strange Universe. Penduduk yang dinamakan ialah Doctor Strange Supreme dan Christine Palmer. Christine mati. Strange Supreme merosakkan alamnya cuba membatalkan kematiannya.",
            "Episod itu ialah What If... Doctor Strange Lost His Heart Instead of His Hands?. Kematian Christine Palmer ialah nexus. Cubaan Strange Supreme untuk membalikkan kematian itu ialah yang merosakkan alam. Watcher kemudian menggunakan Strange itu selepas alam itu sudah rosak.",
            "Baki Doomsday kemudian meninggalkan hanya tiga alam, dan dunia yang rosak ini hilang bersama keruntuhan itu. Penduduk yang dinamakan kekal Doctor Strange Supreme dan Christine Palmer. Wiki MCU menamakan realiti ini Corrupted Doctor Strange Universe. Dunia ini musnah di bawah keruntuhan itu. Sumber: What If...? 1.04 dan senarai alam alternatif wiki MCU.",
        ),
        "e29929" to listOf(
            "Earth-29929 ialah realiti What If episod 1.08, diterbitkan sebagai What If... Ultron Won?. Wiki MCU menyenaraikannya sebagai Age of Ultron Universe. Penduduk yang dinamakan ialah Infinity Ultron dan Watcher. Ini cabang apabila kemenangan Ultron tidak dihentikan di Bumi, dan Watcher ialah pemerhati yang dinamakan di sisi kemenangan itu.",
            "Ultron mengambil Batu Minda dan memusnahkan Bumi. Selepas kemusnahan itu dia bertarung dengan Watcher merentas multiverse. Pengakhiran What If yang diterbitkan bagi dunia ini ialah kemusnahan itu, diikuti pertarungan dengan Watcher. Episod musim pertama ialah sumber kemenangan itu, dan wiki MCU mengekalkan nama Age of Ultron pada Bumi bernombor ini.",
            "Dunia ini musnah. Tiada pemulihan kemudian bagi Bumi ini direkodkan dalam sumber yang disemak. Sumber: What If...? 1.08 dan senarai alam alternatif wiki MCU.",
        ),
        "e32938" to listOf(
            "Earth-32938 ialah Killmonger's War Universe daripada What If...? 1.06. Penduduk yang dinamakan ialah Erik Killmonger dan Tony Stark. Killmonger mendedahkan plot Ten Rings untuk membunuh Stark dan menyelamatkannya daripada cubaan penculikan.",
            "Stark membalas jasa itu dengan membantu Killmonger membina dron bersenjata yang dikuasakan vibranium curi. Killmonger membunuh sepupunya T'Challa apabila T'Challa dipancing ke vibranium itu, dan dia membunuh James Rhodes pada pertemuan yang sama. Dia kemudian memanipulasi Amerika dan Wakanda ke dalam perang. Episod itu ialah What If... Killmonger Rescued Tony Stark?.",
            "Perang Killmonger antara Amerika dan Wakanda ialah pengakhiran diterbitkan episod itu. Baki Doomsday kemudian meninggalkan hanya Earth-10005, Earth-828, dan Earth-616, dan dunia What If ini hilang bersama keruntuhan itu. Sumber: What If...? 1.06 dan senarai alam alternatif wiki MCU.",
        ),
        "e72124" to listOf(
            "Earth-72124 ialah What If 1.07. Wiki MCU menyenaraikannya sebagai Party Prince Thor Universe. Penduduk yang dinamakan ialah Thor dan Frigga. Odin mengembalikan Loki kepada Gergasi Fros. Thor membesar sebagai putera pesta.",
            "Pengembalian Loki oleh Odin kepada Gergasi Fros ialah nexus. Frigga kekal sementara Thor membesar di Asgard tanpa Loki dan menjadi putera parti. Baki Doomsday kemudian meninggalkan hanya tiga alam, dan dunia ini hilang bersama keruntuhan itu.",
            "Thor dan Frigga kekal sebagai penduduk yang dinamakan di Asgard itu. Odin mengembalikan Loki kepada Gergasi Fros, dan Thor membesar di sana sebagai putera parti. Frigga kekal sementara Thor membesar tanpa Loki di Asgard. Wiki MCU menamakan realiti ini Party Prince Thor Universe. Dunia ini musnah di bawah keruntuhan itu. Sumber: What If...? 1.07 dan senarai alam alternatif wiki MCU.",
        ),
        "e625" to listOf(
            "Earth-625 ialah realiti What If Nebula Joined the Nova Corps. Ronan the Accuser membunuh Thanos dan Gamora dan meninggalkan Nebula di angkasa. Irani Rael dan Nova Corps menyelamatkannya. Penduduk yang dinamakan ialah Nebula dan Nova Corps.",
            "Nebula menyertai Nova Corps dan menjadi korpsman yang setia. Senarai yang diterbitkan menyatakan dia menyelamatkan Xandar daripada musuh yang diketahui dan yang tidak diketahui. Serangan Ronan memaksa Nova Prime menutup Perisai Planet di sekeliling Xandar, dan Nebula kemudian berusaha memastikan perisai itu tidak jatuh. Episod itu ialah What If... Nebula Joined the Nova Corps?.",
            "Nebula memastikan perisai Xandar tidak jatuh selepas serangan Ronan. Baki Doomsday kemudian meninggalkan hanya Earth-10005, Earth-828, dan Earth-616, dan dunia ini hilang bersama keruntuhan itu. Sumber: What If...? musim 2 dan halaman Earth-625 wiki MCU.",
        ),
        "e43166" to listOf(
            "Earth-43166 ialah Tesseract-Powered Kahhori Universe daripada What If...? 2.06. Tesseract jatuh ke Bumi semasa Kemusnahan Asgard dan mengisi sebuah tasik di Konfederasi Haudenosaunee dengan tenaganya. Penduduk yang dinamakan ialah Kahhori.",
            "Seorang wanita Mohawk muda bernama Kahhori jatuh ke dalam tasik itu dan memperoleh kuasa luar biasa. Dia menggunakan kuasa itu untuk menghalau conquistador Sepanyol dari kampungnya. Penduduk yang diterbitkan juga termasuk Wáhta dan conquistador Rodrigo Gonzolo. Episod itu ialah What If... Kahhori Reshaped the World?. Wiki MCU menyenaraikan kejatuhan yang sama, tasik itu, dan kuasa Kahhori.",
            "Kahhori menghalau conquistador dari kampungnya selepas tasik Tesseract memberinya kuasa itu. Wiki MCU memetik Avengers: Doomsday untuk status dimusnahkan, dan baki yang diterbitkan kemudian meninggalkan hanya tiga alam. Sumber: What If...? 2.06 dan senarai alam alternatif wiki MCU.",
        ),
        "battleworld" to listOf(
            "Battleworld MCU tidak bernombor. Wikipedia merekodkan bahawa Doctor Doom membentuknya daripada sisa multiverse, khususnya Earth-616 dan Earth-828, pada akhir Avengers: Doomsday. Penduduk yang dinamakan termasuk God Emperor Doom, Reed Richards, Sue Storm, Steve Rogers sebagai Nomad, dan Tony Stark Earth-1438.",
            "Doom membina dunia baharu dan memerintah sebagai God Emperor. Sebuah kapal Stark Solutions dari Earth-1438 kemudian mendarat di sana. Battleworld komik ialah realiti berasingan, Earth-15513. Tiada nombor Bumi MCU diterbitkan untuk dunia ini. Steve Rogers dinamakan sebagai Nomad antara penduduk Battleworld bersama God Emperor Doom. Plot Doomsday Wikipedia menyatakan Doom membina dunia baharu dan memerintah sebagai God Emperor, dan tiada nombor Bumi MCU diterbitkan untuk Battleworld itu.",
            "Battleworld kekal sebagai dunia yang berdiri selepas perlanggaran. Sumber: pengakhiran Avengers: Doomsday dan nota Multiverse Wikipedia.",
        ),
        "e-trn414" to listOf(
            "Earth-TRN414 ialah nombor sementara Marvel Database untuk filem selepas Days of Future Past. TRN bermaksud Temporary Reality Number. Di skrin, Deadpool and Wolverine memanggil francais itu Earth-10005. Nombor itu label pangkalan data, bukan penamaan MCU di skrin.",
            "Penduduk yang dinamakan ialah X-Men garis masa yang disemak. Label ini tidak menggantikan rekod MCU Earth-10005. Kedua-dua nama diterbitkan. Nasib Doomsday yang diterbitkan untuk Bumi francais ialah kemusnahan selepas Doom memusingkan meriam ke dunia itu. Temporary Reality Number ialah makna diterbitkan label TRN. TRN bermaksud Temporary Reality Number, dan Deadpool and Wolverine menggunakan Earth-10005 di skrin untuk francais yang sama.",
            "Dunia ini musnah bersama nasib Doomsday itu. Sumber: halaman Marvel Database Earth-TRN414 dan nama di skrin Deadpool and Wolverine, Earth-10005. Di skrin, Deadpool and Wolverine memanggil francais itu Earth-10005, bukan Earth-TRN414.",
        ),
        "c616" to listOf(
            "Earth-616 komik ialah realiti perdana Marvel Comics, berasingan daripada realiti MCU dengan nombor yang sama. Marvel Database menyenaraikan nama rasmi Earth-616 dan status Existing. Penduduk yang dinamakan termasuk Avengers, Fantastic Four, X-Men, dan Spider-Man. Daredevils nombor 7 menamakan nombor itu.",
            "Secret Wars 2015 berakhir apabila Earth-616 dan Earth-1610 berlanggar dan kedua-dua Bumi dimusnahkan. Doom kemudian membina Battleworld. Bumi komik kemudian dipulihkan. Status Existing pangkalan data mencerminkan kesinambungan yang dipulihkan itu. Earth-616 MCU ialah realiti yang berbeza. Kesinambungan komik yang dipulihkan ialah sebab pangkalan data masih menyenaraikan Existing selepas Secret Wars. Daredevils nombor 7 menamakan nombor komik itu, dan status Existing Marvel Database mencerminkan kesinambungan komik yang dipulihkan selepas Secret Wars.",
            "Bumi komik kekal aktif selepas pemulihan. Sumber: Marvel Comics, halaman Marvel Database Earth-616, dan nota Secret Wars Wikipedia.",
        ),
        "c1610" to listOf(
            "Earth-1610 ialah Alam Ultimate. Marvel Database menyenaraikan Ultimate Spider-Man nombor 1 sebagai penampilan pertama barisan itu, diterbitkan pada September 2000. Penduduk yang dinamakan termasuk Miles Morales, Maker, dan Ultimates. Selepas kematian Peter Parker, Miles Morales muncul sebagai Spider-Man baharu Bumi ini.",
            "Maker mengetahui inkursi dan bersedia untuk perlanggaran terakhir antara Earth-1610 dan Earth-616 komik. Plot Secret Wars di Wikipedia menyatakan dua Bumi itu berlanggar dan kedua-duanya dimusnahkan. Marvel Database merekodkan bahawa Earth-1610 musnah dalam inkursi terakhir itu. Miles Morales menumpang dan kemudian sampai ke dunia yang menyusul Battleworld.",
            "Bumi Ultimate musnah dalam inkursi itu. Maker dan Ultimates kekal pada senarai penduduk Ultimate bersama Miles Morales. Sumber: Ultimate Spider-Man, Secret Wars 2015, halaman Marvel Database Earth-1610, dan plot Secret Wars Wikipedia.",
        ),
        "c65" to listOf(
            "Earth-65 ialah Bumi Spider-Gwen. Marvel Database menyenaraikannya sebagai rumah Spider-Gwen dan memberi status Existing. Penampilan pertama ialah Edge of Spider-Verse nombor 2, diterbitkan pada September 2014. Penduduk yang dinamakan ialah Gwen Stacy sebagai Ghost-Spider dan George Stacy. Di Bumi ini Gwen Stacy digigit labah-labah radioaktif, bukan Peter Parker.",
            "Sejarah Marvel Database menyatakan Peter Parker mengubah dirinya menjadi Lizard, mati, dan Gwen dituduh atas kematian itu lalu menjadi pelarian. George Stacy kekal dinamakan di sisi Gwen. Ghost-Spider menggambarkan dunia itu sebagai rendah kuasa besar, tanpa serangan tetap Bumi Marvel lain. Bumi komik ini berasingan daripada dunia MCU bernombor.",
            "Bumi ini kekal aktif. Marvel Database masih menyenaraikan status Existing, dan tiada pengakhiran Doomsday dilekatkan pada entri komik Earth-65. Sumber: Edge of Spider-Verse nombor 2 dan halaman Marvel Database Earth-65.",
        ),
        "c928" to listOf(
            "Earth-928 ialah Marvel 2099, masa depan mungkin bagi barisan komik yang ditetapkan pada 2099 A.D. Marvel Database menyenaraikan Spider-Man 2099 nombor 1 sebagai penampilan pertama dan memberi status Dimusnahkan. Penduduk yang dinamakan ialah Miguel O'Hara sebagai Spider-Man 2099 dan Doom 2099. O'Hara menjadi penjaga Nueva York sambil menentang Alchemax.",
            "Sejarah yang diterbitkan meletakkan syarikat mega seperti Alchemax dan Stark-Fujikawa di atas masa depan itu, dengan Public Eye sebagai polis mereka. Seorang lelaki yang mendakwa dirinya Doctor Doom kemudian mengambil Latveria dan kemudian jawatan presiden Amerika Syarikat. Penamaan filem Spider-Verse Earth-928B ialah label berasingan dan bukan realiti komik ini.",
            "Bumi ini musnah pada status Marvel Database. Miguel O'Hara dan Doom 2099 kekal sebagai penduduk yang dinamakan pada realiti 2099 itu. Sumber: Spider-Man 2099 nombor 1 dan halaman Marvel Database Earth-928.",
        ),
        "c311" to listOf(
            "Earth-311 ialah Marvel 1602, cabang apabila wira Marvel bangkit dalam latar sejarah 1602. Marvel Database menyenaraikan Neil Gaiman dan Andy Kubert sebagai pencipta, Marvel 1602 nombor 1 sebagai penampilan pertama, dan status Existing. Penduduk yang dinamakan termasuk Sir Nicholas Fury, Peter Parquagh sebagai the Spider, dan Virginia Dare.",
            "Sejarah yang diterbitkan meletakkan Elizabeth I, James VI dari Scotland, dan William Shakespeare di sisi wira itu. Mutan dipanggil witchbreed dan diburu oleh Gereja serta James. Watcher menggambarkan musim wira yang tiba awal. Virginia Dare dinamakan sebagai anak Inggeris pertama yang lahir di Amerika di Bumi ini.",
            "Bumi ini kekal aktif pada status Existing Marvel Database. Peter Parquagh dan Virginia Dare berdiri bersama Sir Nicholas Fury pada senarai penduduk yang diterbitkan. Sumber: Marvel 1602 nombor 1 dan halaman Marvel Database Earth-311.",
        ),
        "c15513" to listOf(
            "Earth-15513 ialah Battleworld komik, planet tampalan Doom selepas multiverse mati. Marvel Database menamakan realiti itu Earth-15513. Penduduk yang dinamakan termasuk God Emperor Doom, Doctor Strange, Thor Corps, dan Sheriff Strange.",
            "Plot Secret Wars di Wikipedia menyatakan Doom, Strange, dan Molecule Man berhadapan dengan Beyonders, dan Battleworld dipasang daripada sisa. Battleworld kemudian dibuka semula apabila Reed membina semula multiverse. Battleworld MCU ialah realiti tidak bernombor yang berasingan. Sheriff Strange dan Thor Corps dinamakan antara penduduk planet tampalan Doom. Plot Secret Wars Wikipedia menyatakan Battleworld dipasang daripada sisa, dan Reed kemudian membina semula multiverse apabila dunia tampalan itu dibuka.",
            "Dunia tampalan itu musnah apabila ia dibuka. Sumber: Secret Wars 2015, halaman Marvel Database Earth-15513, dan plot Secret Wars Wikipedia. Battleworld komik itu kemudian dibuka semula apabila Reed membina semula multiverse.",
        ),
        "c4290001" to listOf(
            "Earth-4290001 ialah Bumi Great Society. Marvel Database menyenaraikan New Avengers jilid 3 nombor 16 sebagai penampilan pertama. Great Society terbentuk selepas Archetypes of Justice jatuh kepada Xeno-Geneticists, dan Society itu diangkat sebagai penyelamat dunia itu. Penduduk yang dinamakan termasuk Sun God, Doctor Spectrum, dan Great Society yang lain.",
            "Society itu menangkis inkursi terdahulu, termasuk pertarungan dengan Mapmakers. Inkursi berikutnya ialah dengan Earth-616 komik. Great Society bertemu Illuminati dan enggan membuat perjanjian senyap. Namor kemudian memusnahkan Earth-4290001 dengan sistem antijirim supaya perlanggaran dengan Earth-616 tidak meragut kedua-dua dunia.",
            "Bumi ini musnah dalam inkursi itu. Great Society, Sun God, dan Illuminati kekal sebagai pihak yang dinamakan pada rekod inkursi Earth-4290001. Sumber: New Avengers jilid 3, Time Runs Out, dan halaman Marvel Database Earth-4290001.",
        ),
    )
}
