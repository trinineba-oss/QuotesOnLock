package com.trinineba.quotesonlock

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max

/** Turns a quote into a picture in the app's theme and hands it to Android's share sheet. */
object QuoteShare {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    /** A story picture: the 9:16 size of Instagram Stories and WhatsApp Status. */
    private const val STORY_HEIGHT = 1920

    /** Shares the quote as a 4:5 picture, or as a tall 9:16 story picture when [story]. */
    fun share(context: Context, quote: Quote, story: Boolean = false, forName: String? = null) {
        val appContext = context.applicationContext
        val bitmap = render(appContext, quote, QuotePrefs(appContext), story, forName)
        val dir = File(appContext.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "quote-${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.updates", file)
        val text = Occasions.forLine(forName)?.let { "$it\n\n${quote.fullText()}" } ?: quote.fullText()
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        context.startActivity(Intent.createChooser(send, "Share quote").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** A 4:5 picture (or 9:16 with [story]): the app theme's artwork, the quote card at the chosen opacity, and a small credit. */
    fun render(context: Context, quote: Quote, prefs: QuotePrefs, story: Boolean = false, forName: String? = null): Bitmap {
        QuoteTypefaces.init(context)
        val height = if (story) STORY_HEIGHT else HEIGHT
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = prefs.theme
        val w = WIDTH.toFloat()
        val h = height.toFloat()
        val density = WIDTH / 360f
        scene(context, canvas, theme, prefs)
        val cardTop = QuoteArt.drawQuoteCard(
            canvas, WIDTH, height, density, density, theme, prefs.style,
            quote.text, quote.byline, prefs.cardOpacity.coerceAtLeast(0.55f), 0.5f, prefs.cardSoftness,
            body = if (quote.isIdea) quote.fullText(withByline = false) else null,
        )
        // Sent to someone: their name above the quote, quietly, in the book face.
        Occasions.forLine(forName)?.let { line ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 20f * density
                textAlign = Paint.Align.CENTER
                typeface = QuoteTypefaces.of(QuoteFont.SERIF)
                color = if (theme.isLight) 0xFF3C2A20.toInt() else 0xFFD9BD86.toInt()
                if (!theme.isLight) setShadowLayer(4f * density, 0f, 1f * density, 0xCC000000.toInt())
            }
            // On a small plate in the card's colour, just above the card, so it reads on any picture.
            val base = max(52f * density, cardTop - 20f * density)
            val half = p.measureText(line) / 2f + 16f * density
            val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ((prefs.cardOpacity.coerceAtLeast(0.55f) * 255).toInt() shl 24) or ((theme.cardColor ?: 0xFF000000.toInt()) and 0x00FFFFFF)
            }
            canvas.drawRoundRect(android.graphics.RectF(w / 2f - half, base - 26f * density, w / 2f + half, base + 10f * density), 14f * density, 14f * density, plate)
            p.clearShadowLayer()
            canvas.drawText(line, w / 2f, base, p)
        }
        val credit = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f * density
            textAlign = Paint.Align.CENTER
            color = Color.argb(150, if (theme.isLight) 60 else 255, if (theme.isLight) 30 else 255, if (theme.isLight) 50 else 255)
            if (!theme.isLight) setShadowLayer(3f * density, 0f, 1f * density, 0xCC000000.toInt())
        }
        canvas.drawText("Quotes on Lock", w / 2f, h - 26f * density, credit)
        return bitmap
    }

    /** Fills [canvas] with [theme]'s artwork, still; [apart] from the pictures on the screen when painted on another thread. */
    internal fun scene(context: Context, canvas: Canvas, theme: AppTheme, prefs: QuotePrefs, apart: Boolean = false) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val density = w / 360f
        when (theme) {
            AppTheme.BLACK -> canvas.drawColor(android.graphics.Color.BLACK)
            AppTheme.STARRY -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, if (StarryArt.tall(w, h)) R.drawable.starry_tall else R.drawable.starry_night))
            AppTheme.VITRUVIAN -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.vitruvian))
            AppTheme.AURORA -> BitmapFactory.decodeResource(context.resources, R.drawable.aurora_still).let { AuroraArt.drawStill(canvas, w, h, prefs.auroraIntensity, it); it.recycle() }
            AppTheme.PINKFLIES -> ButterflyArt.draw(canvas, w, h, 3f, density)
            AppTheme.BUTTERFLY, AppTheme.ONE_LINE, AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.WOODCUT, AppTheme.ENGRAVING, AppTheme.DECO, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.SUNSET, AppTheme.INK_WASH, AppTheme.FIREFLY_SHAPES, AppTheme.WIND, AppTheme.GLASS, AppTheme.WOODBLOCK, AppTheme.LIGHTBOX,
            AppTheme.BOOKSHOP, AppTheme.ATTIC, AppTheme.MOORS, AppTheme.RABBIT_HOLE, AppTheme.STUDY, AppTheme.SECRET_GARDEN, AppTheme.WIZARD, AppTheme.EVEY, AppTheme.MELTING, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.OM, AppTheme.ASHRAM, AppTheme.YANTRA, AppTheme.L_BAR,
            AppTheme.NIGHT_TRAIN, AppTheme.LIGHTHOUSE, AppTheme.ORRERY, AppTheme.WHALE, AppTheme.MORNING, AppTheme.CRANES, AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR,
            AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI, AppTheme.HAVEN, AppTheme.LIBRARY -> {
                SketchArt.attach(context)
                if (apart) SketchArt.apart(theme, canvas, w, h) else SketchArt.draw(theme, canvas, w, h, null)
            }
            AppTheme.NOOK -> NookArt.draw(canvas, w, h, 4f, density)
            AppTheme.DROP -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.drop_still))
            AppTheme.JELLY -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.jelly_still))
            AppTheme.WATER -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.water))
            AppTheme.RAIN -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.rain_still))
            AppTheme.RAIN_NIGHT -> cover(canvas, w, h, BitmapFactory.decodeResource(context.resources, R.drawable.rain_night_still))
            AppTheme.BOOK, AppTheme.SNOW, AppTheme.CANDLE, AppTheme.FIREFLIES, AppTheme.LAVENDER, AppTheme.CLOUDS, AppTheme.WAVES, AppTheme.BAMBOO, AppTheme.ZEN, AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.SEA, AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE, AppTheme.L_KISS -> {
                CalmArt.attach(context)
                CalmArt.draw(theme, canvas, w, h, CalmArt.stillTime(theme), density)
            }
            // The open sky, without the photographs, which come with credits of their own.
            AppTheme.SPACE -> SpaceArt(context).draw(canvas, w, h, 40f, SpaceTrip.Leg(0f, -9, 0L), moving = false)
            AppTheme.CLASSIC -> canvas.drawRect(
                0f, 0f, w, h,
                Paint().apply { shader = LinearGradient(0f, 0f, 0f, h, 0xFF1B2440.toInt(), 0xFF0B0F1E.toInt(), Shader.TileMode.CLAMP) },
            )
        }
    }

    /** Scale to cover the picture, centred. */
    private fun cover(canvas: Canvas, w: Float, h: Float, b: Bitmap) {
        val s = max(w / b.width, h / b.height)
        val dx = (w - b.width * s) / 2f
        val dy = (h - b.height * s) / 2f
        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(s, s)
        canvas.drawBitmap(b, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        b.recycle()
    }
}
