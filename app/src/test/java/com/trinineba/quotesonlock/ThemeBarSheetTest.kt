package com.trinineba.quotesonlock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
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
 * Opt-in: renders every theme with the floating tab bar outlined in red, so text and main objects that sit under the
 * bar are easy to spot. Run with THEME_SHEET=1; the pictures land in app/build/theme-sheet/. Animated themes are
 * drawn still (animated shaders do not run under Robolectric).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ThemeBarSheetTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun renderEveryThemeWithTheBarOutlined() {
        assumeTrue(System.getenv("THEME_SHEET") != null)
        val only = System.getenv("THEME_SHEET_ONLY")?.split(',')?.map { it.trim() }?.toSet()
        val out = File("build/theme-sheet").apply { mkdirs() }
        var current by mutableStateOf(AppTheme.entries.first())
        compose.setContent {
            Box(Modifier.fillMaxSize().background(Color(0xFF202020))) { ThemedBackground(current, animate = false) }
        }
        for (theme in AppTheme.entries) {
            if (only != null && theme.name !in only) continue
            current = theme
            compose.waitForIdle()
            val root = compose.activity.window.decorView
            val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bmp))
            val w = bmp.width.toFloat()
            val h = bmp.height.toFloat()
            val d = w / 411f
            val paint = Paint().apply { color = android.graphics.Color.RED; style = Paint.Style.STROKE; strokeWidth = 2f * d; isAntiAlias = true }
            Canvas(bmp).drawRoundRect(14f * d, h - 100f * d, w - 14f * d, h - 34f * d, 33f * d, 33f * d, paint)
            FileOutputStream(File(out, "${theme.name}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
