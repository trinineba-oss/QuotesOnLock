package com.trinineba.quotesonlock

import android.app.ActivityManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Older and low-memory phones start with a still picture, without being asked, and can still choose to move it. */
@RunWith(RobolectricTestRunner::class)
class MotionOlderPhoneTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test @Config(sdk = [34]) fun aNewPhoneMoves() {
        assertFalse(Motion.olderPhone(context))
        assertEquals(Motion.Hold.NONE, Motion.check(context))
        assertTrue(Motion.allowed(context))
    }

    // Android 11 told through the version number, so the test needs no second Android download on CI.
    @Test @Config(sdk = [34]) fun beforeAndroid12ItHoldsStillWithoutAsking() {
        org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build.VERSION::class.java, "SDK_INT", 30)
        try {
            assertEquals(Motion.Hold.OLDER_PHONE, Motion.check(context))
            assertEquals("still", Motion.choice(context, Motion.Hold.OLDER_PHONE))
            assertFalse(Motion.allowed(context))
            Motion.choose(context, Motion.Hold.OLDER_PHONE, "move")
            assertTrue(Motion.allowed(context))
        } finally {
            org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build.VERSION::class.java, "SDK_INT", 34)
        }
    }

    @Test @Config(sdk = [34]) fun aLowMemoryPhoneHoldsStill() {
        shadowOf(context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).setIsLowRamDevice(true)
        assertEquals(Motion.Hold.OLDER_PHONE, Motion.check(context))
    }
}
