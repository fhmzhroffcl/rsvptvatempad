package com.tempadrsvp.eink.cover

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max

data class CoverCandidate(
    val url: String,
    val title: String,
    val author: String,
    val source: String,
    val widthHint: Int,
    val score: Float
)

interface CoverHttp {
    fun get(url: String): ByteArray?
}

class UrlCoverHttp : CoverHttp {
    override fun get(url: String): ByteArray? {
        return try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TemPadRSVP/5.3.0 (XTEINK S4)")
            }
            conn.inputStream.use { it.readBytes() }.also { conn.disconnect() }
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Finds the published cover: Open Library search, then covers.openlibrary.org,
 * then Google Books thumbnails. Embedded art is not used here.
 */
class CoverLookup(private val http: CoverHttp) {

    fun candidates(identity: BookIdentity): List<CoverCandidate> {
        val found = ArrayList<CoverCandidate>()
        verifiedOverride(identity)?.let { found += it }
        val english = prefersEnglish(identity.title)
        found += openLibrary(identity, englishOnly = english)
        if (english && found.none { it.score >= 0.45f }) found += openLibrary(identity, englishOnly = false)
        if (found.none { it.score >= 0.45f }) found += googleBooks(identity, englishOnly = english)
        if (english && found.none { it.score >= 0.45f }) found += googleBooks(identity, englishOnly = false)
        return found
            .filter { it.score >= 0.28f }
            .sortedWith(compareByDescending<CoverCandidate> { it.score }.thenByDescending { it.widthHint })
            .distinctBy { it.url }
    }

    fun download(candidate: CoverCandidate): ByteArray? {
        val bytes = http.get(candidate.url) ?: return null
        if (bytes.size < 800) return null
        return bytes
    }

    private fun openLibrary(identity: BookIdentity, englishOnly: Boolean): List<CoverCandidate> {
        val q = buildString {
            append("https://openlibrary.org/search.json?limit=8")
            append("&fields=title,author_name,cover_i,cover_edition_key,key,isbn,language")
            if (englishOnly) append("&language=eng")
            if (identity.isbn.isNotBlank()) append("&isbn=").append(enc(identity.isbn))
            else {
                append("&title=").append(enc(identity.title))
                if (identity.author.isNotBlank()) append("&author=").append(enc(identity.author))
            }
        }
        val body = http.get(q)?.toString(Charsets.UTF_8) ?: return emptyList()
        val docs = try {
            JSONObject(body).optJSONArray("docs") ?: JSONArray()
        } catch (_: Exception) {
            return emptyList()
        }
        val out = ArrayList<CoverCandidate>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val title = doc.optString("title")
            val author = doc.optJSONArray("author_name")?.optString(0).orEmpty()
            val languages = doc.optJSONArray("language")
            val englishHit = languages == null || languages.length() == 0 || (0 until languages.length()).any {
                languages.optString(it).equals("eng", ignoreCase = true)
            }
            if (englishOnly && !englishHit && !titleLooksEnglish(title)) continue
            var score = similarity(identity, title, author)
            if (englishOnly && englishHit) score = (score + 0.08f).coerceAtMost(1f)
            if (englishOnly && !titleLooksEnglish(title)) score *= 0.55f
            val isbn = doc.optJSONArray("isbn")?.optString(0).orEmpty().ifBlank { identity.isbn }
            val olid = doc.optString("cover_edition_key").ifBlank {
                doc.optString("key").substringAfterLast('/')
            }
            val coverId = doc.optInt("cover_i", 0)
            val url = when {
                coverId > 0 -> "https://covers.openlibrary.org/b/id/$coverId-L.jpg?default=false"
                olid.isNotBlank() -> "https://covers.openlibrary.org/b/olid/$olid-L.jpg?default=false"
                isbn.isNotBlank() -> "https://covers.openlibrary.org/b/isbn/$isbn-L.jpg?default=false"
                else -> continue
            }
            out += CoverCandidate(url, title, author, "openlibrary", 500, score)
        }
        return out
    }

    private fun googleBooks(identity: BookIdentity, englishOnly: Boolean): List<CoverCandidate> {
        val q = enc(listOf(identity.title, identity.author, identity.isbn).filter { it.isNotBlank() }.joinToString(" "))
        val lang = if (englishOnly) "&langRestrict=en" else ""
        val body = http.get("https://www.googleapis.com/books/v1/volumes?q=$q&maxResults=6$lang")
            ?.toString(Charsets.UTF_8) ?: return emptyList()
        val items = try {
            JSONObject(body).optJSONArray("items") ?: JSONArray()
        } catch (_: Exception) {
            return emptyList()
        }
        val out = ArrayList<CoverCandidate>()
        for (i in 0 until items.length()) {
            val info = items.optJSONObject(i)?.optJSONObject("volumeInfo") ?: continue
            val title = info.optString("title")
            val author = info.optJSONArray("authors")?.optString(0).orEmpty()
            val language = info.optString("language")
            if (englishOnly && language.isNotBlank() && !language.startsWith("en", ignoreCase = true)) continue
            val links = info.optJSONObject("imageLinks") ?: continue
            val raw = links.optString("extraLarge")
                .ifBlank { links.optString("large") }
                .ifBlank { links.optString("medium") }
                .ifBlank { links.optString("thumbnail") }
                .ifBlank { links.optString("smallThumbnail") }
            if (raw.isBlank()) continue
            val url = zoomGoogle(raw)
            val width = when {
                links.has("extraLarge") -> 800
                links.has("large") -> 600
                links.has("medium") -> 400
                else -> 128
            }
            out += CoverCandidate(url, title, author, "google", width, similarity(identity, title, author))
        }
        return out
    }

    companion object {
        /**
         * Verified published-cover lookup IDs for Fahim's S4 library.
         * Only Open Library cover IDs are stored; images are fetched at runtime.
         */
        val VERIFIED_OVERRIDES: List<VerifiedCover> = listOf(
            VerifiedCover("the disappearers", "james", 15273668),
            VerifiedCover("project hail mary", "weir", 12455001),
            VerifiedCover("no longer human", "dazai", 15142271),
            VerifiedCover("nineteen eighty four", "orwell", 15286255),
            VerifiedCover("nineteen eighty-four", "orwell", 15286255),
            VerifiedCover("the odyssey", "homer", 8100018),
            VerifiedCover("crime and punishment", "dostoevsky", 9411898),
            VerifiedCover("crime and punishment", "dostoyevsky", 9411898),
            VerifiedCover("wuthering heights", "bronte", 14750745),
            VerifiedCover("the financier", "dreiser", 11618889),
            VerifiedCover("the prince", "machiavelli", 15283552),
            VerifiedCover("the art of war", "sun", 859604),
            VerifiedCover("frankenstein", "shelley", 15266215),
            VerifiedCover("jekyll and mr hyde", "stevenson", 109055),
            VerifiedCover("the strange case of dr jekyll and mr hyde", "stevenson", 109055),
            VerifiedCover("murder must advertise", "sayers", 13911352),
            VerifiedCover("the turn of the screw", "james", 181493),
            VerifiedCover("the man who was thursday", "chesterton", 6997088),
            VerifiedCover("free culture", "lessig", 111093),
            VerifiedCover("brave new world revisited", "huxley", 15185160),
            VerifiedCover("finnegans wake", "joyce", 15406966),
            VerifiedCover("the war of the worlds", "wells", 14265131),
            VerifiedCover("the time machine", "wells", 15377955),
            VerifiedCover("the fall of the house of usher", "poe", 11695570),
            VerifiedCover("utopia", "more", 13182727),
            VerifiedCover("the beginning of infinity", "deutsch", 10870600)
        )

        fun verifiedOverride(identity: BookIdentity): CoverCandidate? {
            val title = normalize(identity.title)
            val author = normalize(identity.author)
            val hit = VERIFIED_OVERRIDES.firstOrNull { row ->
                if (!titleMatches(title, row.titleKey)) return@firstOrNull false
                if (row.authorKey.isBlank() || author.isBlank()) true
                else author.contains(row.authorKey) || tokenScore(identity.author, row.authorKey) >= 0.34f
            } ?: return null
            return CoverCandidate(
                url = "https://covers.openlibrary.org/b/id/${hit.coverId}-L.jpg?default=false",
                title = identity.title,
                author = identity.author,
                source = "openlibrary",
                widthHint = 800,
                score = 1f
            )
        }

        fun prefersEnglish(title: String): Boolean {
            val letters = title.filter { it.isLetter() }
            if (letters.isEmpty()) return true
            val latin = letters.count { it.code < 0x0250 }
            if (latin * 10 < letters.length * 8) return false
            val words = normalize(title).split(' ').filter { it.isNotBlank() }.toSet()
            return words.none { it in NON_ENGLISH_MARKERS }
        }

        fun titleLooksEnglish(title: String): Boolean {
            val n = normalize(title)
            if (n.contains("zeitmaschine") || n.contains("die zeit")) return false
            return prefersEnglish(title)
        }

        fun keepOriginalTitle(title: String): Boolean =
            title.contains("dark reign", ignoreCase = true)

        fun titleMatches(title: String, key: String): Boolean {
            val left = coreTitle(title)
            val right = coreTitle(key)
            if (left == right) return true
            return right.length >= 16 && (left.contains(right) || right.contains(left) && left.length >= 16)
        }

        private fun coreTitle(text: String): String =
            normalize(text).removePrefix("the ").trim()

        fun normalize(text: String): String =
            text.lowercase()
                .replace('é', 'e').replace('ë', 'e').replace('ö', 'o')
                .replace(Regex("[^a-z0-9\\u3400-\\u4dbf\\u4e00-\\u9fff\\uf900-\\ufaff]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()

        fun zoomGoogle(url: String): String {
            var next = url.replace("http://", "https://")
            next = next.replace("zoom=1", "zoom=0").replace("zoom=5", "zoom=0")
            if (!next.contains("zoom=")) next += if (next.contains("?")) "&zoom=0" else "?zoom=0"
            return next.replace("&edge=curl", "")
        }

        fun similarity(identity: BookIdentity, title: String, author: String): Float {
            val titleScore = tokenScore(identity.title, title)
            val authorScore = if (identity.author.isBlank() || author.isBlank()) 0.35f else tokenScore(identity.author, author)
            return (titleScore * 0.72f + authorScore * 0.28f).coerceIn(0f, 1f)
        }

        private fun tokenScore(a: String, b: String): Float {
            val left = tokens(a)
            val right = tokens(b)
            if (left.isEmpty() || right.isEmpty()) return 0f
            val hit = left.count { it in right }
            return hit / max(left.size, right.size).toFloat()
        }

        private fun tokens(text: String): Set<String> {
            val out = LinkedHashSet<String>()
            normalize(text).split(' ').map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
                val cjk = part.filter { com.tempadrsvp.eink.text.Cjk.isIdeograph(it) }
                if (cjk.isNotEmpty()) {
                    out.add(cjk)
                    if (cjk.length == 1) out.add(cjk)
                    for (i in 0 until cjk.length - 1) out.add(cjk.substring(i, i + 2))
                }
                val latin = part.filter { it in 'a'..'z' || it in '0'..'9' }
                if (latin.length > 1 && latin !in STOP) out.add(latin)
            }
            return out
        }

        private val STOP = setOf("the", "a", "an", "of", "and", "or")
        private val NON_ENGLISH_MARKERS = setOf(
            "der", "die", "das", "und", "ein", "eine",
            "le", "la", "les", "une", "des",
            "el", "los", "las", "una",
            "dan", "yang", "untuk"
        )

        private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    }
}

data class VerifiedCover(
    val titleKey: String,
    val authorKey: String,
    val coverId: Int
)
