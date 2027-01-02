package com.trinineba.quotesonlock

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import kotlin.math.max

/**
 * The street behind the Rain wallpaper: the same houses and wet road all day, lit as at dawn, by day, in the evening and
 * at night, each slowly giving way to the next (the pictures come from tools/rain_street.py). The card's colours go with it.
 */
internal object RainStreet {
    enum class Part(
        @DrawableRes val scene: Int,
        @DrawableRes val fog: Int,
        @DrawableRes val still: Int,
        @DrawableRes val frame: Int,
        @DrawableRes val card: Int,
        /** How much falling rain shows in the air, and how much the glow outside lightens a drop. */
        val streaks: Float,
        val lensLift: Float,
        val cardColor: Int,
        val accent: Int,
    ) {
        DAWN(
            R.drawable.rain_dawn_scene, R.drawable.rain_dawn_fog, R.drawable.rain_dawn_still, R.drawable.rain_dawn_frame, R.drawable.notif_frame_rain_dawn,
            0.7f, 0.25f, 0xFF35303F.toInt(), 0xFFFFD9B8.toInt(),
        ),
        DAY(
            R.drawable.rain_day_scene, R.drawable.rain_day_fog, R.drawable.rain_day_still, R.drawable.rain_day_frame, R.drawable.notif_frame_rain_day,
            1f, 0f, 0xFF263038.toInt(), 0xFFC9DCEB.toInt(),
        ),
        EVENING(
            R.drawable.rain_evening_scene, R.drawable.rain_evening_fog, R.drawable.rain_evening_still, R.drawable.rain_evening_frame, R.drawable.notif_frame_rain_evening,
            0.45f, 0.35f, 0xFF1E2444.toInt(), 0xFFFFC99A.toInt(),
        ),
        NIGHT(
            R.drawable.rain_night_scene, R.drawable.rain_night_fog, R.drawable.rain_night_still, R.drawable.rain_night_frame, R.drawable.notif_frame_rain_night,
            0.2f, 0.5f, 0xFF141A2A.toInt(), 0xFFFFC27A.toInt(),
        ),
    }

    /** [from] giving way to [to], [step] of [STEPS] of the way there; 0 while nothing is changing. */
    data class Light(val from: Part, val to: Part, val step: Int) {
        val amount: Float get() = step / STEPS.toFloat()
        val streaks: Float get() = from.streaks + (to.streaks - from.streaks) * amount
        val lensLift: Float get() = from.lensLift + (to.lensLift - from.lensLift) * amount
        /** The part whose colours suit it. */
        val part: Part get() = if (step * 2 < STEPS) from else to
    }

    /** A change takes this many small steps, each too slight to see. */
    const val STEPS = 60

    private class Change(val start: Float, val end: Float, val from: Part, val to: Part)

    private val CHANGES = listOf(
        Change(5f, 6f, Part.NIGHT, Part.DAWN), Change(7.25f, 8.75f, Part.DAWN, Part.DAY),
        Change(16.5f, 18f, Part.DAY, Part.EVENING), Change(19.5f, 21f, Part.EVENING, Part.NIGHT),
    )

    fun light(hour: Float = HavenLake.hourNow()): Light {
        for (c in CHANGES) {
            if (hour < c.start) return Light(c.from, c.from, 0)
            if (hour < c.end) {
                val step = ((hour - c.start) / (c.end - c.start) * STEPS).toInt()
                return if (step == 0) Light(c.from, c.from, 0) else Light(c.from, c.to, step)
            }
        }
        return Light(Part.NIGHT, Part.NIGHT, 0)
    }

    fun part(hour: Float = HavenLake.hourNow()): Part = light(hour).part

    /** One of the street's pictures in [light]: while one part gives way to the next, the two laid over each other. */
    fun mixed(resources: Resources, light: Light, of: (Part) -> Int): Bitmap {
        val b = BitmapFactory.decodeResource(resources, of(light.from), BitmapFactory.Options().apply { inScaled = false; inMutable = light.step > 0 })
        if (light.step > 0) {
            val over = BitmapFactory.decodeResource(resources, of(light.to), BitmapFactory.Options().apply { inScaled = false })
            Canvas(b).drawBitmap(over, 0f, 0f, Paint().apply { alpha = (light.amount * 255).toInt() })
            over.recycle()
        }
        return b
    }

    /** The street as a picture that doesn't move, over the whole of a [w] x [h] canvas. */
    fun drawStill(canvas: Canvas, w: Int, h: Int, resources: Resources, light: Light = light()) {
        fun put(id: Int, alpha: Int) {
            val b = BitmapFactory.decodeResource(resources, id)
            val s = max(w / b.width.toFloat(), h / b.height.toFloat())
            val m = Matrix().apply { setScale(s, s); postTranslate((w - b.width * s) / 2f, (h - b.height * s) / 2f) }
            canvas.drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha })
            b.recycle()
        }
        put(light.from.still, 255)
        if (light.step > 0) put(light.to.still, (light.amount * 255).toInt())
    }
}

/** The rain falling on that window, on the GPU (Android 13+). One for each place that draws it. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class RainGlass(private val resources: Resources) {
    private val shader = RuntimeShader(RainArt.SHADER)
    private var at: RainStreet.Light? = null
    private var scene: BitmapShader? = null
    private var fog: BitmapShader? = null
    private var wide = 1
    private var tall = 1

    /** Ready to paint a [w] x [h] screen, [seconds] into the rain. */
    fun shader(w: Float, h: Float, seconds: Float, light: RainStreet.Light = RainStreet.light()): RuntimeShader {
        if (light != at || scene == null || fog == null) {
            scene = mixed(light) { it.scene }
            fog = mixed(light) { it.fog }
            at = light
        }
        RainArt.bind(shader, scene!!, fog!!, wide, tall, w, h, seconds, streaks = light.streaks, lensLift = light.lensLift)
        return shader
    }

    private fun mixed(light: RainStreet.Light, of: (RainStreet.Part) -> Int): BitmapShader {
        val b = RainStreet.mixed(resources, light, of)
        wide = b.width
        tall = b.height
        return BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }
    }
}
