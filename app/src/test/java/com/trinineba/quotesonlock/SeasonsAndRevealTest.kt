package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonsAndRevealTest {
    /** Every theme in the app before the Seasons pass. They stay free for everyone, for good. */
    private val freeForever = setOf(
        "classic", "black", "starry", "aurora", "book", "butterfly", "space", "water", "rain", "rainnight", "snow", "candle",
        "fireflies", "lavender", "clouds", "waves", "bamboo", "zen", "drop", "jelly", "blossom", "mountains", "lanterns", "leaves",
        "sea", "paint_tetons", "paint_maroon", "paint_bigsur", "paint_monument", "paint_lakedusk", "paint_autumn", "paint_snow",
        "paint_sunflowers", "paint_plains", "living_blossom", "living_lanterns", "living_meadow", "living_candle", "living_space",
        "living_bar", "living_kiss", "vitruvian",
        // added since, free too
        "nook", "oneline", "cyanotype", "puppets", "neon", "woodcut", "engraving", "deco", "manuscript", "riso", "sunset",
        "inkwash", "fireflyshapes", "wind", "glass", "woodblock", "lightbox",
        "bookshop", "attic", "moors", "rabbithole", "study", "secretgarden", "wizard",
    )

    @Test fun noExistingThemeGoesBehindThePass() {
        val taken = Seasons.themes.map { it.theme.key }.filter { it in freeForever }
        assertTrue("themes that were free and must stay free: $taken", taken.isEmpty())
    }

    @Test fun everySeasonalThemeCreditsItsArt() {
        Seasons.themes.forEach { s ->
            assertTrue("${s.theme.label}: no art style", s.artStyle.isNotBlank())
            assertTrue("${s.theme.label}: no credit", s.credit.length > 20)
        }
        assertEquals("the pass is offered only once there is something in it", Seasons.themes.isNotEmpty(), Seasons.offered)
    }

    @Test fun seasonalThemesSitInTheirOwnGroup() {
        val seasonal = Seasons.themes.map { it.theme }.toSet()
        ThemeGroups.groups.filter { it.first != "Seasons" }.forEach { (name, list) ->
            assertTrue("$name holds a seasonal theme", list.none { it in seasonal })
        }
    }

    @Test fun revealIsShortWhateverTheLength() {
        assertEquals(1200L, DailyReveal.wordsMillis(3))
        assertEquals(2600L, DailyReveal.wordsMillis(200))
        assertTrue(DailyReveal.wordsMillis(15) in 1200L..2600L)
    }
}
