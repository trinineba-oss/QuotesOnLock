package com.trinineba.quotesonlock

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Full-screen pop-ups draw behind the status bar and the phone's own buttons or gesture bar, so each one must keep its
 * content clear of them (a theme preview's "Use it now" once sat under the gesture bar, twice: the second time because
 * the phone told the pop-up nothing about its navigation bar).
 */
class InsetsTest {
    @Test fun fullScreenPopUpsGoThroughTheOneHelper() {
        val dir = File("src/main/java/com/trinineba/quotesonlock")
        dir.listFiles()!!.filter { it.extension == "kt" && it.name != "FullScreenDialog.kt" }.forEach { f ->
            assertTrue("${f.name}: use FullScreenDialog for a full-screen pop-up", !f.readText().contains("usePlatformDefaultWidth = false"))
        }
        val helper = File(dir, "FullScreenDialog.kt").readText()
        assertTrue(helper.contains("decorFitsSystemWindows = false"))
    }

    @Test fun theBottomAlwaysKeepsSomeRoom() {
        assertEquals(24.dp, barPadding(0.dp, 0.dp).calculateBottomPadding())
        assertEquals(48.dp, barPadding(30.dp, 48.dp).calculateBottomPadding())
        assertEquals(30.dp, barPadding(30.dp, 0.dp).calculateTopPadding())
    }

    @Test fun everyFullScreenPopUpUsesItsPadding() {
        val dir = File("src/main/java/com/trinineba/quotesonlock")
        dir.listFiles()!!.filter { it.extension == "kt" && it.name != "FullScreenDialog.kt" }.forEach { f ->
            val src = f.readText()
            var i = src.indexOf("FullScreenDialog(onDismissRequest")
            while (i >= 0) {
                assertTrue("${f.name}: a full-screen pop-up should pad for the bars", src.substring(i, minOf(src.length, i + 1500)).contains("padding(bars)"))
                i = src.indexOf("FullScreenDialog(onDismissRequest", i + 1)
            }
        }
    }
}
