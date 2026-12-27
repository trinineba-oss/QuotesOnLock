package com.trinineba.quotesonlock

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Nothing someone writes is lost by going back before pressing a button. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class DraftTest {
    @get:Rule val rule = createComposeRule()
    private val context: android.content.Context = ApplicationProvider.getApplicationContext()
    private val prefs = QuotePrefs(context)
    private val hour = 3_600_000L

    @Test fun aDraftIsThereWhenYouComeBackAndGoneOnceKept() {
        Draft(prefs, "worry").text = "The rent\n\nand the car"
        val again = Draft(prefs, "worry")
        assertEquals("The rent\n\nand the car", again.text)
        again.clear()
        assertEquals("", Draft(prefs, "worry").text); assertNull(prefs.raw.getString("draft_worry", null))
    }

    @Test fun anEveningsWordsDoNotTurnUpTheNextWeek() {
        Draft(prefs, "ritual_good", hours = 12).text = "Rain on the roof"
        val now = System.currentTimeMillis()
        assertEquals("Rain on the roof", Draft(prefs, "ritual_good", hours = 12, now = now + 2 * hour).text)
        assertEquals("", Draft(prefs, "ritual_good", hours = 12, now = now + 7 * 24 * hour).text)
    }

    @Test fun clearingWhatWasThereIsRemembered() {
        Draft(prefs, "x", start = "Be kind").text = ""
        assertEquals("", Draft(prefs, "x", start = "Be kind").text)
        Draft(prefs, "x", start = "Be kind").text = "Be kind"
        assertNull(prefs.raw.getString("draft_x", null))
    }

    @Test fun theLifelineIsSavedAsItIsTyped() {
        rule.setContent { LifelineScreen(prefs, QuoteRepository(context, prefs)) {} }
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Hold on until morning.")
        rule.waitForIdle()
        assertEquals("Hold on until morning.", prefs.lifelineLetter)
        rule.onAllNodesWithText("Save").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test fun draftsAreNotPutInABackup() {
        Draft(prefs, "worry").text = "Something half said"
        assertFalse("Something half said" in Backup.export(context))
    }
}
