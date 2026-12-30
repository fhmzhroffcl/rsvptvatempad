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
        val extra = if (bm) extraBm(earth) else extraEn(earth)
        val status = earth.catalogStatus.name
        return if (bm) {
            listOf(
                "FAIL KES PVM. ${earth.designation}. ${earth.nameBm}. ${earth.canonLabel()}. Cop status: $status.",
                "SUMBER. ${earth.sourceBm}. VARIAN. ${earth.charactersBm}.",
                "PERISTIWA. ${earth.nexusBm} ${earth.sourceNote}",
                extra,
                "SEBAB FAIL. ${reasonBm(earth)}",
                "PETIKAN. ${earth.citeUrl}"
            )
        } else {
            listOf(
                "TVA CASE FILE. ${earth.designation}. ${earth.nameEn}. ${earth.canonLabel()}. Status stamp: $status.",
                "SOURCE OF RECORD. ${earth.sourceEn}. VARIANTS ON FILE. ${earth.charactersEn}.",
                "NEXUS AND EVENT. ${earth.nexusEn} ${earth.sourceNote}",
                extra,
                "PRUNE OR DESTROY REASON. ${reasonEn(earth)}",
                "CITE. ${earth.citeUrl}"
            )
        }.map { it.replace(Regex("\\s+"), " ").trim() }
    }

    fun lines(earth: EarthRecord, statusLabel: String): List<String> {
        val bm = L10n.isBm
        val head = listOf(
            "TVA CASE FILE",
            earth.designation,
            earth.name(),
            earth.canonLabel(),
            "STATUS  $statusLabel",
            "SOURCE  ${earth.source()}",
            "VARIANTS  ${earth.characters()}"
        )
        val body = ArrayList<String>()
        paragraphs(earth, bm).forEach { para ->
            if (body.isNotEmpty()) body.add("")
            body.addAll(wrap(para, 54))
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

    private fun reasonEn(earth: EarthRecord): String = when (earth.catalogStatus) {
        EarthStatus.SACRED -> "Sacred Timeline hold. A field prune cannot erase this file."
        EarthStatus.ACTIVE -> "File remains open. No prune order is on record for this branch."
        EarthStatus.PRUNED -> "TVA or field prune. The branch is cut and the residents are filed to the Void or removed from the Sacred Timeline."
        EarthStatus.DESTROYED -> "Reality lost. Incursion, bomb, cannon, or the Doomsday collapse ended this branch. The Archive keeps the report."
        EarthStatus.INCURSION -> "Incursion watch. Two realities occupy the same coordinates and one of them will not survive contact."
    }

    private fun reasonBm(earth: EarthRecord): String = when (earth.catalogStatus) {
        EarthStatus.SACRED -> "Tahanan Garis Masa Suci. Pangkasan lapangan tidak boleh memadam fail ini."
        EarthStatus.ACTIVE -> "Fail masih dibuka. Tiada arahan pangkas untuk cabang ini."
        EarthStatus.PRUNED -> "Pangkasan PVM atau lapangan. Cabang dipotong dan fail dihantar ke Arkib."
        EarthStatus.DESTROYED -> "Realiti hilang. Inkursi, bom, meriam, atau keruntuhan Doomsday menamatkan cabang ini."
        EarthStatus.INCURSION -> "Pemerhatian inkursi. Dua realiti berkongsi koordinat."
    }

    private fun extraEn(earth: EarthRecord): String = when (earth.id) {
        "e616" -> "Desk note. Multiverse of Madness names this reality Earth-616 on screen. Doomsday ends when Earth-616 and Earth-828 collide and Doom builds Battleworld from the wreck. Analysts keep the Sacred flag so a field prune cannot delete the prime MCU file."
        "e199999" -> "Desk note. The Official Handbook number Earth-199999 is an alias for the same MCU reality later named Earth-616. It is not the Fantastic Four Earth. The file stays separate because both numbers are published."
        "e838" -> "Desk note. Earth-838 is the Illuminati reality. Their Strange caused an incursion. This is not Earth-828 and not the 2005 Fantastic Four films. MCU Wiki status Destroyed is cited to Doomsday."
        "e828" -> "Desk note. Earth-828 is The Fantastic Four: First Steps and Doctor Doom's Earth. The last Doomsday collision is with Earth-616. Reed, Sue, Johnny, Ben, and Victor von Doom are the named residents."
        "e10005" -> "Desk note. Earth-10005 is the Fox X-Men continuity used on screen in Deadpool and Wolverine. Doomsday: this Earth wars with Earth-1127, survives by destroying it, then Doom turns the Earth-10005 cannon on this world."
        "e1127" -> "Desk note. Earth-1127 is the Doomsday Spider-Man universe protected by a version of Peter Parker. Magneto detonates the antimatter bomb and destroys it. MCU Wiki keeps Earth-96283 as a separate Organic Webbing entry."
        "e1438" -> "Desk note. Earth-1438 is Tony Stark's Earth, destroyed in an incursion. A Stark Solutions craft escapes and later lands on Battleworld. The variant is not the Earth-616 Stark file."
        "e96283" -> "Desk note. Earth-96283 is the Raimi Spider-Man universe. The number is a wiki designation marked mentioned, not spoken in No Way Home. Doomsday says only three universes remain after the Earth-1127 war."
        "e120703" -> "Desk note. Earth-120703 is the Webb Amazing Spider-Man continuity pulled into No Way Home. The wiki marks the number as mentioned. The Doomsday collapse leaves three universes."
        "e688" -> "Desk note. Earth-688 is the Venom universe of Eddie Brock. The wiki places it beside the No Way Home crossings. Doomsday's remaining-universe count files this world Destroyed."
        "e121698" -> "Desk note. Earth-121698 is the 2005 Fantastic Four film continuity. Members are pruned to the Void in Deadpool and Wolverine. It is not Earth-828 and not Earth-838."
        "e617" -> "Desk note. Earth-617 is Defender Strange's reality according to Sam Raimi's commentary, not an on-screen number. The film opens with that Strange and America Chavez in the Gap Junction. Defender Strange dies."
        "utopia" -> "Desk note. Unnumbered. America Chavez and her mothers' home. No Earth number is given on screen. The wiki lists it as the Utopian Parallel."
        "darkhold" -> "Desk note. Unnumbered. A Strange who dreamwalked with the Darkhold. His reality is a ruined incursion world. Earth-838's Strange caused a separate incursion. Neither ruined world is given an Earth number on the wiki list."
        "paint" -> "Desk note. Unnumbered. Strange and America fall through a universe whose terrain is liquid paint. No residents are named. Wikipedia describes the pair crashing through about twenty universes."
        "comicworld" -> "Desk note. Unnumbered. A two-dimensional world drawn like comic pages, crossed during the multiverse fall. No Earth number and no named residents."
        "e1130" -> "Desk note. Earth-1130 is the New York 2012 branch from the Time Heist. Loki's escape with the Tesseract is the nexus the TVA hunts. The branched timeline is pruned."
        "heist2014" -> "Desk note. Unnumbered. 2014 branch where the Avengers take the Power and Soul Stones, and a 2014 Thanos follows them forward. The wiki lists it as the Cosmic Time Heist Universe."
        "stevebranch" -> "Desk note. Unnumbered. Steve stays with Peggy. Doomsday says a Loki later moves Steve and Peggy to Earth-828 to escape the TVA. No Earth number is published for the married-life branch."
        "e62171" -> "Desk note. Earth-62171 is Sylvie's branched reality. The TVA hunts her as a variant. She later kills He Who Remains at the Citadel at the End of Time."
        "e1247" -> "Desk note. Earth-1247 is Cyclist Loki L1247, pruned by the TVA. One of the numbered Lokis shown in the Void setup."
        "void" -> "Desk note. Unnumbered. The Void is the end-of-time dumping ground for pruned people and objects. Alioth consumes what arrives. Deadpool and Wolverine uses the Void and Cassandra Nova. No Earth number is assigned."
        "citadel" -> "Desk note. Unnumbered. He Who Remains rules the Citadel until Sylvie kills him. In season 2 the Citadel lies in ruins and Loki takes the throne among the timelines."
        "loom" -> "Desk note. Unnumbered. The Temporal Loom weaves raw time and fails under the branches. Ouroboros explains the machine. Loki becomes the tree holding the timelines. Doomsday: Doom kills that Loki and takes the World Heart."
        "e3311987" -> "Desk note. Earth-3311987 is a branched 1982. Sylvie arrives through He Who Remains' TemPad and lives quietly until the TVA finds her."
        "mobiuslife" -> "Desk note. Unnumbered Loki season 2 branch. When the Loom fails, Mobius is dropped into his life on Earth as Don. No Earth number."
        "oblife" -> "Desk note. Unnumbered Loki season 2 branch. Ouroboros is placed in his life on Earth as A.D. Doug when the Loom fails. No Earth number."
        "noor" -> "Desk note. Unnumbered dimension, not a numbered Earth. The Clandestines were exiled from Noor. Kamala Khan herself is an Earth-616 character. Doomsday sources checked do not name Noor, so the file stays Active."
        "marvels" -> "Desk note. Unnumbered. The Marvels ends with Monica Rambeau stranded in a reality where Maria Rambeau is Binary and Hank McCoy is Beast. Doomsday later leaves three universes."
        "oldlogan" -> "Desk note. Unnumbered. One of the Wolverine realities Deadpool visits while the TVA hunts a replacement anchor being. Old Man Logan is the named resident."
        "e701306" -> "Desk note. Earth-701306 is Elektra's reality. She is pruned and sent to the Void, then recruited for the Void resistance in Deadpool and Wolverine."
        "e26320" -> "Desk note. Earth-26320 is Blade's reality. He is pruned to the Void and fights with the resistance."
        "e66345" -> "Desk note. Earth-66345 is Kid Deadpool's numbered variant reality. Most Deadpool Corps worlds on the wiki list have no number. This one does. Doomsday's three-universe remainder files it Destroyed."
        "e82111" -> "Desk note. Earth-82111 is the What If Captain Carter reality. Peggy takes the serum. A Captain Carter also sits on the Earth-838 Illuminati; that is a different Carter."
        "e21818" -> "Desk note. Earth-21818 is the What If reality where T'Challa is taken by the Ravagers instead of Peter Quill."
        "e89521" -> "Desk note. Earth-89521 is the What If zombie outbreak. Quantum Realm infection spreads across this Earth. Marvel Zombies continues the file."
        "e51825" -> "Desk note. Earth-51825 is What If 1.03. Hank Pym kills the Avengers candidates after Hope van Dyne dies on a S.H.I.E.L.D. mission."
        "e91233" -> "Desk note. Earth-91233 is What If 1.04. Christine dies. Strange Supreme breaks his universe trying to undo her death. The Watcher later uses this Strange."
        "e29929" -> "Desk note. Earth-29929 is What If 1.08. Ultron takes the Mind Stone and destroys Earth. He later fights the Watcher across the multiverse."
        "e32938" -> "Desk note. Earth-32938 is What If 1.06. Killmonger saves Tony Stark and uses that debt to start a war."
        "e72124" -> "Desk note. Earth-72124 is What If 1.07. Odin returns Loki to the Frost Giants. Thor grows up a party prince."
        "e625" -> "Desk note. Earth-625 is What If season 2. Nebula joins the Nova Corps and defends Xandar."
        "e43166" -> "Desk note. Earth-43166 is What If 2.06. The Tesseract falls in the Haudenosaunee Confederacy. Kahhori gains its power."
        "battleworld" -> "Desk note. Unnumbered in the MCU. Doom builds Battleworld from the collision of Earth-616 and Earth-828 and rules as God Emperor. Comic Battleworld is a separate file, Earth-15513."
        "e-trn414" -> "Desk note. Earth-TRN414 is a Marvel Database temporary number for the post-Days of Future Past films. On screen, Deadpool and Wolverine calls that franchise Earth-10005. Canon is marked COMICS because the number is a database label."
        "c616" -> "Desk note. Comics Earth-616 is the prime Marvel Comics reality, separate from the MCU file of the same number. Secret Wars 2015 ends as Earth-616 and Earth-1610 collide. The comics Earth is later restored. Marvel Database status Existing."
        "c1610" -> "Desk note. Earth-1610 is the Ultimate Universe. The final Time Runs Out incursion is Earth-1610 against Earth-616. Both Earths are destroyed. Miles Morales later reaches the restored comics Earth-616."
        "c65" -> "Desk note. Earth-65 is the Spider-Gwen Earth. Gwen Stacy is bitten instead of Peter Parker. Marvel Database status Existing. First appearance Edge of Spider-Verse 2."
        "c928" -> "Desk note. Earth-928 is Marvel 2099, the future reality of Miguel O'Hara. Marvel Database status Destroyed. This catalog does not merge the Spider-Verse film designation Earth-928B into the comics file."
        "c311" -> "Desk note. Earth-311 is Marvel 1602. Heroes awaken in 1602. Marvel Database status Existing. First appearance Marvel 1602 1."
        "c15513" -> "Desk note. Earth-15513 is comics Battleworld, Doom's patchwork planet after the multiverse dies. Battleworld is later unmade when Reed rebuilds the multiverse. MCU Battleworld is filed separately and is unnumbered."
        "c4290001" -> "Desk note. Earth-4290001 is the Great Society Earth. They refuse to destroy another Earth to stop an incursion. The Illuminati destroy Earth-4290001 to save Earth-616 during Time Runs Out."
        else -> "Desk note. This file is taken from the sourced catalog row. Unnumbered realities stay labeled UNNUMBERED."
    }

    private fun extraBm(earth: EarthRecord): String =
        "Nota meja. ${earth.nameBm}. ${earth.nexusBm} Sumber: ${earth.sourceBm}."
}
