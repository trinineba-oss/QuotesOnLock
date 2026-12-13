package com.trinineba.quotesonlock

import com.trinineba.quotesonlock.StoreUpdate.State as S
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StoreUpdateTest {
    @Test fun theCardShowsOnlyWhileThereIsSomethingToDo() {
        assertFalse(StoreUpdate.shows(S.None, hiddenToday = false, laterThisVisit = false))
        assertTrue(StoreUpdate.shows(S.Available, hiddenToday = false, laterThisVisit = false))
        assertTrue(StoreUpdate.shows(S.Downloading(0.4f), hiddenToday = true, laterThisVisit = true))
        assertTrue(StoreUpdate.shows(S.Ready, hiddenToday = true, laterThisVisit = false))
    }

    @Test fun laterPutsItOffButNeverHidesADownload() {
        assertFalse("Later hides an offer until tomorrow", StoreUpdate.shows(S.Available, hiddenToday = true, laterThisVisit = false))
        assertFalse("Next time I open it hides a finished download", StoreUpdate.shows(S.Ready, hiddenToday = false, laterThisVisit = true))
    }

    @Test fun progressIsAShareOfTheWhole() {
        assertNull(StoreUpdate.progress(10, 0))
        assertEquals(0.25f, StoreUpdate.progress(25, 100)!!, 0.0001f)
        assertEquals(1f, StoreUpdate.progress(120, 100)!!, 0.0001f)
    }

    @Test fun onlyThePlayBuildAsksPlay() {
        val github = File("src/github/java/com/trinineba/quotesonlock/StoreUpdates.kt").readText()
        assertFalse(github.contains("appupdate"))
        assertTrue(File("src/play/java/com/trinineba/quotesonlock/StoreUpdates.kt").readText().contains("AppUpdateType.FLEXIBLE"))
        // The Play build has no internet permission; in-app updates go through the Play Store app and need none.
        assertFalse(File("src/main/AndroidManifest.xml").readText().contains("android.permission.INTERNET"))
    }
}
