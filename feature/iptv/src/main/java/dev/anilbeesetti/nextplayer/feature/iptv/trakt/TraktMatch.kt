package dev.anilbeesetti.nextplayer.feature.iptv.trakt

import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryItem
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryKind
import java.text.Normalizer
import kotlinx.serialization.Serializable

/** A movie's or show's ids on Trakt; [trakt] is enough for every call. */
@Serializable
data class TraktIds(
    val trakt: Long,
    val slug: String? = null,
    val imdb: String? = null,
    val tmdb: Long? = null,
)

/** A movie or show on the Trakt watchlist. */
data class TraktTitle(
    val kind: LibraryKind,
    val title: String,
    val year: Int?,
    val ids: TraktIds,
    val listedAt: String? = null,
)

/** A watchlist title and the library items that are it (a provider may list one title twice). */
data class WatchlistMatch(val title: TraktTitle, val items: List<LibraryItem>)

/**
 * Finds watchlist titles in an IPTV library. Providers decorate names ("EN - Dune (2021) 4K",
 * "|FI| Dune"), so names are cleaned and compared loosely; a TMDB id, when the provider gives one,
 * wins over the name.
 */
object TraktMatch {

    fun match(watchlist: List<TraktTitle>, library: List<LibraryItem>): List<WatchlistMatch> {
        val byTmdb = library.filter { it.tmdb != null }.groupBy { it.tmdb }
        val byKey = library.groupBy { key(it.name) }
        return watchlist.map { title ->
            val tmdb = title.ids.tmdb?.toString()?.let { byTmdb[it] }.orEmpty()
            val items = tmdb.ifEmpty {
                byKey[key(title.title)].orEmpty().filter { yearFits(it, title.year) }
            }
            WatchlistMatch(title, items.distinctBy { it.id })
        }
    }

    /** No year on either side fits; else a year off by one still does (release vs premiere). */
    private fun yearFits(item: LibraryItem, year: Int?): Boolean {
        val itemYear = item.year?.toIntOrNull()
            ?: YEAR_IN_NAME.find(item.name)?.value?.toIntOrNull()
        return year == null || itemYear == null || kotlin.math.abs(itemYear - year) <= 1
    }

    /** The title without provider tags, year and quality: what to search Trakt for. */
    fun cleanTitle(name: String): String {
        var text = name.trim()
        while (true) {
            val stripped = LEADING_TAG.replaceFirst(text, "").trim()
            if (stripped == text || stripped.isEmpty()) break
            text = stripped
        }
        while (true) {
            val stripped = TRAILING_TAG.replaceFirst(text, "").trim()
            if (stripped == text || stripped.isEmpty()) break
            text = stripped
        }
        return text
    }

    /** Compare form: no accents, case, punctuation or leading "The". */
    fun key(name: String): String {
        val plain = Normalizer.normalize(cleanTitle(name), Normalizer.Form.NFD)
            .replace(COMBINING, "")
            .lowercase()
            .replace("&", " and ")
        return plain.replace(NON_ALNUM, " ").trim()
            .removePrefix("the ")
            .replace(" ", "")
    }

    /** "EN - ", "|FI| ", "[4K] ", "NF: " before the title. */
    private val LEADING_TAG = Regex(
        """^(?:[\[|(][^\])|]{1,16}[\])|]\s*[-:|]?|[A-Z0-9+]{2,5}\s*[-:|•]\s)""",
    )

    /** "(2021)", "- 2021", "[MULTI-SUB]", "4K", "1080p" after the title. */
    private val TRAILING_TAG = Regex(
        """(?:\s*[\[(][^\])]*[\])]|\s+-?\s*(?:19|20)\d{2}|\s+(?:4K|UHD|FHD|HD|SD|HEVC|H265|""" +
            """1080p|720p|2160p|MULTI(?:-?SUB)?|SUB|DUB|HDR)|\s*[-|:]\s*)$""",
        RegexOption.IGNORE_CASE,
    )
    private val YEAR_IN_NAME = Regex("""(?<=\()(?:19|20)\d{2}(?=\))""")
    private val COMBINING = Regex("""\p{Mn}+""")
    private val NON_ALNUM = Regex("""[^a-z0-9]+""")
}
