package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Opt-in: renders each theme's wake for a new quote (see [QuoteWake]) as numbered frames, with the floating tab bar
 * outlined in red, so the moments can be reviewed and turned into clips. Run with WAKE_FRAMES=1 (and WAKE_ONLY=a
 * comma-separated list of theme names to limit it); the frames land in app/build/wake-frames/<THEME>/. The drawn
 * scenes are drawn moving; the others play their wake over their still picture (shaders do not run here).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WakeFramesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun renderEachThemesWake() {
        assumeTrue(System.getenv("WAKE_FRAMES") != null)
        val only = System.getenv("WAKE_ONLY")?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet()?.takeIf { it.isNotEmpty() }
        val fps = (System.getenv("WAKE_FPS") ?: "15").toInt()
        val out = File("build/wake-frames").apply { mkdirs() }
        SketchArt.attach(compose.activity)
        CalmArt.attach(compose.activity)
        var current by mutableStateOf(AppTheme.entries.first())
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF202020))) { ThemedBackground(current, animate = false) }
        }
        val w = 540
        val h = 1170
        val lead = 0.4f
        val frames = ((lead + QuoteWake.SECONDS + 0.3f) * fps).toInt()
        for (theme in AppTheme.entries) {
            if (only != null && theme.name !in only) continue
            if (theme == AppTheme.CLASSIC || theme == AppTheme.STARRY) continue
            val dir = File(out, theme.name).apply { mkdirs() }
            val sketch = theme in SKETCHED
            var still: Bitmap? = null
            if (!sketch) {
                current = theme
                compose.waitForIdle()
                val root = compose.activity.window.decorView
                val big = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(big))
                still = Bitmap.createScaledBitmap(big, w, h, true)
            }
            val t0 = if (sketch) SketchArt.stillTime(theme) else 0f
            for (i in 0 until frames) {
                val time = i / fps.toFloat()
                val u = time - lead
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                if (sketch) {
                    SketchArt.draw(theme, c, w.toFloat(), h.toFloat(), t0 + time, if (u in 0f..QuoteWake.SECONDS) u else -1f)
                } else {
                    c.drawBitmap(still!!, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                    if (u in 0f..QuoteWake.SECONDS) WakeArt.draw(theme, c, w.toFloat(), h.toFloat(), u, t0 + time, w / 411f)
                }
                val d = w / 411f
                val paint = Paint().apply { color = android.graphics.Color.RED; style = Paint.Style.STROKE; strokeWidth = 1.5f * d; isAntiAlias = true }
                c.drawRoundRect(14f * d, h - 100f * d, w - 14f * d, h - 34f * d, 33f * d, 33f * d, paint)
                FileOutputStream(File(dir, "f%03d.png".format(i))).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
            }
        }
    }

    private companion object {
        val SKETCHED = setOf(
            AppTheme.BUTTERFLY, AppTheme.ONE_LINE, AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.WOODCUT,
            AppTheme.ENGRAVING, AppTheme.DECO, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.SUNSET, AppTheme.INK_WASH,
            AppTheme.FIREFLY_SHAPES, AppTheme.WIND, AppTheme.GLASS, AppTheme.WOODBLOCK, AppTheme.LIGHTBOX, AppTheme.BOOKSHOP,
            AppTheme.ATTIC, AppTheme.MOORS, AppTheme.RABBIT_HOLE, AppTheme.STUDY, AppTheme.SECRET_GARDEN, AppTheme.WIZARD,
            AppTheme.EVEY, AppTheme.MELTING, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.CHAKRA, AppTheme.LOTUS,
            AppTheme.OM, AppTheme.ASHRAM, AppTheme.YANTRA, AppTheme.L_BAR, AppTheme.NIGHT_TRAIN, AppTheme.LIGHTHOUSE,
            AppTheme.ORRERY, AppTheme.WHALE, AppTheme.MORNING, AppTheme.CRANES, AppTheme.WORDS, AppTheme.AFFIRM,
            AppTheme.YOU_ARE, AppTheme.IRON_HOUR, AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI,
            AppTheme.LIBRARY, AppTheme.NOOK, AppTheme.FIREFLIES, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.CANDLE, AppTheme.BLOSSOM,
            AppTheme.MOUNTAINS, AppTheme.SEA,
        )
    }
}
