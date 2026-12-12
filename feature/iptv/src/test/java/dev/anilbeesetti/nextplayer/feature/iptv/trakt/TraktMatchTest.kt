package dev.anilbeesetti.nextplayer.feature.iptv.trakt

import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryItem
import dev.anilbeesetti.nextplayer.feature.iptv.model.LibraryKind
import org.junit.Assert.assertEquals
import org.junit.Test

class TraktMatchTest {

    @Test
    fun providerTagsYearAndQualityAreStripped() {
        assertEquals("Dune", TraktMatch.cleanTitle("EN - Dune (2021) 4K"))
        assertEquals("Dune", TraktMatch.cleanTitle("|FI| Dune"))
        assertEquals("Dune: Part Two", TraktMatch.cleanTitle("[MULTI] Dune: Part Two [2024]"))
        assertEquals("1917", TraktMatch.cleanTitle("1917"))
        assertEquals("WALL-E", TraktMatch.cleanTitle("WALL-E"))
    }

    @Test
    fun keysIgnoreCaseAccentsPunctuationAndLeadingThe() {
        assertEquals(TraktMatch.key("The Office"), TraktMatch.key("EN - Office"))
        assertEquals(TraktMatch.key("Amélie"), TraktMatch.key("Amelie (2001)"))
        assertEquals(TraktMatch.key("Fast & Furious"), TraktMatch.key("Fast and Furious"))
    }

    @Test
    fun tmdbWinsThenNameWithYearWithinOne() {
        val library = listOf(
            item("1", "EN - Dune (2021)", year = "2021"),
            item("2", "Dune (1984)", year = "1984"),
            item("3", "Duna", tmdb = "438631"),
            item("4", "FI - Dune", year = "2022"),
        )
        val (byTmdb, byName) = TraktMatch.match(
            listOf(
                title("Dune", 2021, tmdb = 438631),
                title("Dune", 2021, tmdb = null),
            ),
            library,
        )
        assertEquals(listOf("3"), byTmdb.items.map { it.id })
        assertEquals(listOf("1", "4"), byName.items.map { it.id })
    }

    @Test
    fun missingTitleHasNoItems() {
        val match = TraktMatch.match(listOf(title("Heat", 1995)), listOf(item("1", "Heist")))
        assertEquals(emptyList<LibraryItem>(), match.single().items)
    }

    private fun item(id: String, name: String, year: String? = null, tmdb: String? = null) =
        LibraryItem(
            id = id,
            kind = LibraryKind.MOVIES,
            name = name,
            year = year,
            tmdb = tmdb,
        )

    private fun title(name: String, year: Int, tmdb: Long? = null) = TraktTitle(
        kind = LibraryKind.MOVIES,
        title = name,
        year = year,
        ids = TraktIds(trakt = 1, tmdb = tmdb),
    )
}
