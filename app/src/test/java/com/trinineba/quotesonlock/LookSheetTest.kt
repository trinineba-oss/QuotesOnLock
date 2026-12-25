package com.trinineba.quotesonlock

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

/** Changing the picture from Today: the two-part button, the chooser and the shuffle. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-mdpi")
class LookSheetTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val rule = createComposeRule()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)
    private var theme by mutableStateOf(AppTheme.STARRY)
    private var open by mutableStateOf(true)
    private var more = false

    private fun sheet() = rule.setContent { Box(Modifier.fillMaxSize()) { LookSheet(open, theme, prefs, { theme = it }, { more = true }) { open = false } } }

    @Test fun everyPictureIsInTheChooserOnce() = assertEquals(AppTheme.entries.sortedBy { it.key }, Looks.of(Looks.ALL, prefs).sortedBy { it.key })

    @Test fun aSurpriseIsAlwaysAChangeAndNeverAPlainPage() {
        val random = Random(4); var now = AppTheme.HAVEN; val met = mutableSetOf<AppTheme>()
        repeat(3000) { val t = Looks.next(Looks.of(Looks.ALL, prefs), now, random)!!; assertNotEquals(now, t); now = t; met += t }
        assertEquals(AppTheme.entries.toSet() - AppTheme.CLASSIC - AppTheme.BLACK, met)
        assertNull(Looks.next(listOf(now), now)); assertNull(Looks.next(listOf(AppTheme.CLASSIC, AppTheme.BLACK), now))
        prefs.theme = AppTheme.SNOW; prefs.shuffleTheme(); assertNotEquals(AppTheme.SNOW, prefs.theme)
    }

    @Test fun heartsAreKept() {
        Looks.love(prefs, AppTheme.SNOW, true); Looks.love(prefs, AppTheme.EVEY, true)
        assertEquals(listOf(AppTheme.EVEY, AppTheme.SNOW), Looks.of(Looks.FAVOURITES, prefs))
        Looks.love(prefs, AppTheme.EVEY, false); assertEquals(listOf(AppTheme.SNOW), Looks.loved(prefs))
    }

    @Test fun aTapUsesThePictureAtOnce() {
        sheet(); rule.onNodeWithContentDescription(AppTheme.AURORA.label).performClick()
        assertEquals(AppTheme.AURORA, theme)
        rule.onNodeWithContentDescription(AppTheme.AURORA.label).assertIsSelected(); rule.onNodeWithText(AppTheme.AURORA.label).assertIsDisplayed()
        rule.onNodeWithText("Done").performClick(); rule.runOnIdle { assertTrue(!open) }
    }

    @Test fun surpriseStaysInTheMoodChosen() {
        sheet(); rule.onNodeWithText("Yoga & stillness").performScrollTo().performClick()
        val mood = Looks.of("Yoga & stillness", prefs)
        repeat(12) { rule.onNodeWithText("Surprise me").performClick(); rule.runOnIdle { assertTrue(theme in mood) } }
    }

    @Test fun aHeartOpensFavourites() {
        sheet(); rule.onNodeWithContentDescription("Add to your favourite pictures").performClick()
        rule.onNodeWithText(Looks.FAVOURITES).performClick()
        rule.onNodeWithContentDescription(AppTheme.STARRY.label).assertIsSelected()
        rule.onNodeWithText("Surprise me").performClick(); rule.runOnIdle { assertEquals("the only favourite", AppTheme.STARRY, theme) }
        // taking the last heart away leaves the empty mood
        rule.onNodeWithContentDescription("In your favourite pictures").performClick()
        rule.onNodeWithContentDescription(AppTheme.AURORA.label).assertIsDisplayed()
    }

    @Test fun autoChangeIsSetHere() {
        sheet(); rule.onNodeWithText("Auto-change: off").performClick(); rule.onNodeWithText("A new one each day").performClick()
        rule.onNodeWithText("Auto-change: daily").assertIsDisplayed(); assertEquals("daily", prefs.randomTheme); assertTrue(prefs.randomThemeDay.isNotEmpty())
        rule.onNodeWithText("Text, card and more").performClick(); assertTrue(more)
    }
}
