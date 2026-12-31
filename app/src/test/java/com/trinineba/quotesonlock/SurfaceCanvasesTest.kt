package com.trinineba.quotesonlock

import android.graphics.Canvas
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** One surface is never drawn on in two ways, which can bring the whole app down. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SurfaceCanvasesTest {
    private val hard = Canvas()
    private val soft = Canvas()
    private val canvases = SurfaceCanvases()

    private fun lock(hardware: Canvas? = hard, usable: Boolean = true, throws: Boolean = false) =
        canvases.lock({ usable }, { if (throws) throw IllegalStateException("released") else hardware }, { soft })

    @Test fun aMissedFrameIsMissedNotDrawnTheOtherWay() {
        canvases.renewed()
        assertSame(hard, lock())
        assertNull(lock(hardware = null))
        assertNull(lock(throws = true))
        assertSame(hard, lock())
    }

    @Test fun aSurfaceWithoutTheChipStaysOrdinary() {
        canvases.renewed()
        assertSame(soft, lock(hardware = null))
        assertSame(soft, lock())
        canvases.gone(); canvases.renewed()
        assertSame(hard, lock())
    }

    @Test fun nothingIsDrawnWithoutASurface() {
        assertNull(lock())
        canvases.renewed()
        assertNull(lock(usable = false))
        assertSame(hard, lock())
        canvases.gone()
        assertNull(lock())
    }
}
