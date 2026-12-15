package com.trinineba.quotesonlock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "The stars wake" on Starry Night: the timing, which stars light, and the shader's matching array. */
class StarryStarsTest {
    // The painting covering a 1080 x 2340 phone, anchored at the top, as the app and wallpaper draw it.
    private val ih = 2340f
    private val iw = 1280f * ih / 1014f
    private val left = (1080f - iw) / 2f

    @Test fun runsOnlyForItsLength() {
        assertEquals(-1f, StarryStars.progress(0L, 5_000L))
        assertEquals(1f, StarryStars.progress(1_000L, 2_000L))
        assertEquals(-1f, StarryStars.progress(1_000L, 1_000L + (StarryStars.SECONDS * 1000).toLong() + 1))
    }

    @Test fun starsLightInTurnThenRest() {
        val early = StarryStars.uniform(0.3f, left, 0f, iw, ih, 1080f)
        val lit = (0 until StarryStars.COUNT).map { early[it * 4 + 3] }
        // The first visible star is at full brightness, a later one has not started yet.
        assertEquals(1f, lit.max(), 0.001f)
        assertTrue(lit.count { it > 0f } < lit.count { it == 0f })
        val done = StarryStars.uniform(StarryStars.SECONDS, left, 0f, iw, ih, 1080f)
        assertTrue((0 until StarryStars.COUNT).all { done[it * 4 + 3] == 0f })
        assertTrue(StarryStars.uniform(-1f, left, 0f, iw, ih, 1080f).all { it == 0f })
    }

    @Test fun onlyStarsOnScreenTakePart() {
        var visible = 0
        for (step in 0..40) {
            val u = step * 0.06f
            val a = StarryStars.uniform(u, left, 0f, iw, ih, 1080f)
            visible = maxOf(visible, (0 until StarryStars.COUNT).count { a[it * 4 + 2] > 0f })
            for (i in 0 until StarryStars.COUNT) if (a[i * 4 + 2] > 0f) {
                assertTrue(a[i * 4] > -a[i * 4 + 2] && a[i * 4] < 1080f + a[i * 4 + 2])
            }
        }
        assertTrue(visible in 4 until StarryStars.COUNT)
    }

    @Test fun shaderHoldsEveryStar() {
        assertTrue(SWIRL_SHADER.contains("uniform float4 stars[${StarryStars.COUNT}];"))
        assertTrue(SWIRL_SHADER.contains("i < ${StarryStars.COUNT}"))
    }
}
