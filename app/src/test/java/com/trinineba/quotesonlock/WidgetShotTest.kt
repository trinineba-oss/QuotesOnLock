package com.trinineba.quotesonlock

import android.appwidget.AppWidgetManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Opt-in (WIDGET_SHOT=1): draws the large and small widgets on a picture theme and on Classic, to app/build/widget-shot/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetShotTest {
    @Test fun widgets() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = QuotePrefs(context)
        val repo = QuoteRepository(context)
        prefs.currentText = "The best way out is always through."; prefs.currentAuthor = "Robert Frost, A Servant to Servants"
        val out = File("build/widget-shot").apply { mkdirs() }
        val d = context.resources.displayMetrics.density
        listOf(AppTheme.P_TETONS, AppTheme.STARRY, AppTheme.CLASSIC).forEach { theme ->
            prefs.theme = theme
            listOf(false to (340 to 190), true to (340 to 110)).forEach { (small, size) ->
                val rv = QuoteWidgets.views(context, AppWidgetManager.getInstance(context), 1, prefs, repo, small)
                val parent = FrameLayout(context)
                val v = rv.apply(context, parent)
                val w = (size.first * d).toInt(); val h = (size.second * d).toInt()
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                v.layout(0, 0, w, h)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                Canvas(bmp).also { it.drawColor(0xFF6B7A8A.toInt()) }.let { v.draw(it) }
                FileOutputStream(File(out, "${theme.name.lowercase()}-${if (small) "small" else "large"}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}
