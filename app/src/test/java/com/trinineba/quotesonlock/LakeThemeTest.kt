package com.trinineba.quotesonlock

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Haven's lake as a theme for the whole app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class LakeThemeTest {
    @After fun tearDown() { HavenLake.testHour = null }

    @Test fun `the lake is listed with a group of its own, not under More`() {
        assertEquals("Haven and Evey", ThemeGroups.groupOf(AppTheme.HAVEN))
        assertTrue(ThemeGroups.groups.none { it.first == "More" })
    }

    @Test fun `its picture and its words go from day to night together`() {
        HavenLake.testHour = 8f
        assertTrue(ThemeGroups.light(AppTheme.HAVEN)); assertEquals(R.drawable.haven_frame, themePicture(AppTheme.HAVEN))
        HavenLake.testHour = 22f
        assertTrue(!ThemeGroups.light(AppTheme.HAVEN)); assertEquals(R.drawable.haven_night_frame, themePicture(AppTheme.HAVEN))
    }

    @Test fun `the light changes at each part of the day`() {
        fun card(h: Float): Any? { HavenLake.testHour = h; return AppTheme.HAVEN.colorScheme(0.7f)!!.primary }
        assertEquals(4, setOf(card(8f), card(14f), card(18f), card(22f)).size)
    }
}
