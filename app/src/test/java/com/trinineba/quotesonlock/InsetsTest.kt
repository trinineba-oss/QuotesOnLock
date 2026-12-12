package com.trinineba.quotesonlock

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Full-screen pop-ups draw behind the status bar and the phone's own buttons or gesture bar, so each one must keep its
 * content clear of them (a theme preview's "Use it now" once sat under the gesture bar).
 */
class InsetsTest {
    @Test fun fullScreenDialogsStayClearOfTheSystemBars() {
        val dir = File("src/main/java/com/trinineba/quotesonlock")
        dir.listFiles()!!.filter { it.extension == "kt" }.forEach { f ->
            val src = f.readText()
            var i = src.indexOf("usePlatformDefaultWidth = false")
            while (i >= 0) {
                val call = src.substring(i, minOf(src.length, i + 200))
                assertTrue("${f.name}: a full-screen dialog should handle the bars itself", call.contains("decorFitsSystemWindows = false"))
                val body = src.substring(i, minOf(src.length, i + 1500))
                assertTrue("${f.name}: a full-screen dialog should pad for the system bars", body.contains("systemBarsPadding()"))
                i = src.indexOf("usePlatformDefaultWidth = false", i + 1)
            }
        }
    }
}
