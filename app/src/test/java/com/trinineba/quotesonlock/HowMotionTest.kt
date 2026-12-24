package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Every motion picture belongs to a real thing in How things work, or to a Great Idea with a diagram, and draws at any moment without failing. With
 * HOW_SHEET=1 it also saves a strip of frames for each (HOW_SHEET_ONLY="Echoes,The Lightning Rod" for some) in
 * app/build/how-sheet/, to look at.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class HowMotionTest {
    @get:Rule(order = 0) val notices = StateNotices()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun everySceneIsAThing() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val things = Things.sections(context).flatMap { s -> s.things.map { it.ref } }.toSet()
        val missing = HowScenes.all.keys.filter { it !in things && Diagrams.of(it) == null }
        assertTrue("Not a thing or an idea with a diagram: $missing", missing.isEmpty())
    }

    @Test fun everySceneDraws() {
        val sheet = System.getenv("HOW_SHEET") != null
        val only = System.getenv("HOW_SHEET_ONLY")?.split(',')?.map { it.trim() }?.toSet()
        val times = if (sheet) (System.getenv("HOW_TIMES") ?: "0.8,2.4,3.6,5.0,6.4,8.0,9.6,11.2").split(',').map { it.toFloat() } else listOf(0.5f, 2.5f, 6f, 13f)
        val out = File("build/how-sheet").apply { mkdirs() }
        var ref by mutableStateOf(HowScenes.all.keys.first())
        var at by mutableFloatStateOf(0f)
        compose.setContent {
            MaterialTheme(colorScheme = AppTheme.P_TETONS.colorScheme(0.9f) ?: darkColorScheme()) {
                Box(Modifier.background(Color(0xFF111A28)).padding(8.dp).width(360.dp)) {
                    val scene = HowScenes.all.getValue(ref)
                    val steps = (Diagrams.of(ref) as? Diagram.Flow)?.steps ?: emptyList()
                    key(ref, at) { HowMotionView(ref, scene, steps, Diagrams.of(ref)?.caption ?: "", at = at) }
                }
            }
        }
        for (r in HowScenes.all.keys) {
            if (only != null && r !in only) continue
            val frames = times.map { t ->
                ref = r; at = t
                compose.waitForIdle()
                val root = compose.activity.window.decorView
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                // The picture reports its step while drawing, and the words underneath follow a frame later.
                root.draw(Canvas(bmp))
                repeat(2) { compose.mainClock.advanceTimeByFrame(); compose.waitForIdle() }
                root.draw(Canvas(bmp))
                bmp
            }
            if (sheet) {
                val d = frames[0].width / 411f
                val w = (376 * d).toInt()
                val h = (340 * d).toInt()
                val strip = Bitmap.createBitmap(w * frames.size, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(strip)
                frames.forEachIndexed { i, f -> c.drawBitmap(Bitmap.createBitmap(f, 0, 0, w, h), (i * w).toFloat(), 0f, null) }
                FileOutputStream(File(out, r.replace(' ', '_') + ".png")).use { strip.compress(Bitmap.CompressFormat.PNG, 90, it) }
            }
        }
    }
}
