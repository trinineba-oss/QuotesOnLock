package com.trinineba.quotesonlock

import android.app.WallpaperColors
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.PI
import kotlin.math.max

/**
 * Live wallpaper: the lock-screen theme's artwork (optionally moving) with today's quote drawn on
 * it. Animates only while visible and at most ~30 frames a second.
 */
class QuoteWallpaperService : WallpaperService() {
    private companion object {
        /** WallpaperManager.COMMAND_TAP: a tap on an empty spot of the home screen. */
        const val WallpaperManager_COMMAND_TAP = "android.wallpaper.tap"

        /** The same on the lock screen, on the phones that report it. */
        const val COMMAND_LOCK_TAP = "android.wallpaper.lockscreen_tap"

        /** How long a new quote takes to fade in over the old one. */
        const val CARD_FADE_MS = 600f

        /** Width to height of the centred panel a tall scene is drawn in on a wide screen. */
        const val PANEL_ASPECT = 0.56f

        /** Where the name of a sight in Deep space is written on the lock screen, down the screen. */
        const val NAME_AT = 0.90f

        /** Before trying again when a frame could not be drawn, in milliseconds. */
        const val MISSED_MS = 300L

        /** Pictures that are themselves wide, which fill a wide screen edge to edge. */
        val FULL_WIDTH = setOf(AppTheme.STARRY, AppTheme.CLOUDS, AppTheme.BLACK, AppTheme.JELLY)
    }

    override fun onCreateEngine(): Engine = QuoteEngine()

    private inner class QuoteEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val prefs = QuotePrefs(this@QuoteWallpaperService)
        private val handler = Handler(Looper.getMainLooper())
        // Animation clock: adds up time at the chosen motion speed, so a speed change never jumps.
        private var clock = 0f
        /** When the last picture was drawn, by the clock the screen keeps (ns). */
        private var lastFrame = System.nanoTime()
        /** Where in her evening Evey starts, different each time. */
        private val eveyFrom by lazy { EveyPlan.shared.somewhere() }
        private var visible = false
        private var width = 0
        private var height = 0
        private val bitmaps = HashMap<Int, Bitmap>()
        private var swirl: RuntimeShader? = null
        private var swirlFailed = false
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val frame = Runnable { draw() }

        /** Deep space goes with the screen, so its stars glide (see [SkyPace.least]). */
        private val beat = object : android.view.Choreographer.FrameCallback {
            override fun doFrame(nanos: Long) {
                if (nanos - lastFrame in 0 until (pace?.least ?: SkyPace.FINE_NS)) { android.view.Choreographer.getInstance().postFrameCallback(this); return }
                SkyPace.beat(nanos)
                draw(nanos)
            }
        }

        private fun unplan() { handler.removeCallbacks(frame); android.view.Choreographer.getInstance().removeFrameCallback(beat) }

        private fun plan() {
            if (gliding()) android.view.Choreographer.getInstance().postFrameCallbackDelayed(beat, if (pace?.cruising == true) SkyPace.CRUISE_SLEEP else 0L)
            else handler.postDelayed(frame, gap())
        }

        private fun gliding() = theme == AppTheme.SPACE && moving() && pace?.resting != true
        private val canvases = SurfaceCanvases()

        // The night skies keep their own places and pace, and come to rest some time after anything happens (see SkyPace).
        private val space by lazy { SpaceArt(this@QuoteWallpaperService) }
        private val starry by lazy { StarryArt(this@QuoteWallpaperService) }
        private val aurora by lazy { AuroraArt(this@QuoteWallpaperService) }
        private var pace: SkyPace? = null
        private var paceTheme: AppTheme? = null
        private var awakeAt = SystemClock.uptimeMillis()
        private var shownAt = 0L

        /** Something happened that wakes a resting sky; the next frame follows straight away. */
        private fun rouse() {
            awakeAt = SystemClock.uptimeMillis()
            if (visible && pace?.resting == true) { lastFrame = System.nanoTime(); unplan(); handler.post(frame) }
        }

        /** How fast the scene's clock runs just now: a night sky slows to a stop, the others keep going. */
        private fun rate(dt: Float): Float {
            if (!SkyPace.has(theme)) { pace = null; paceTheme = null; return 1f }
            if (paceTheme != theme) { pace = SkyPace.of(theme); paceTheme = theme; awakeAt = SystemClock.uptimeMillis() }
            return pace!!.step(dt, (SystemClock.uptimeMillis() - awakeAt) / 1000f)
        }

        /** Milliseconds to the next frame. */
        private fun gap(): Long = when {
            !SkyPace.has(theme) || !moving() -> 33L
            waking() -> SkyPace.QUICK_MS
            else -> SkyPace.CALM_MS
        }

        private val theme: AppTheme
            get() = (prefs.lockTheme ?: prefs.theme).let { if (it == AppTheme.CLASSIC) AppTheme.STARRY else it }

        private val keyguard by lazy { getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager }

        /** True behind the apps (unlocked), false on the lock screen. */
        private fun onHome(): Boolean = !isPreview && !keyguard.isKeyguardLocked

        // Unlocking (and locking) changes which layout fits, so redraw then.
        private val lockChange = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
                if (visible) { unplan(); handler.post(frame) }
            }
        }

        // Swiping between home pages slides the picture a little (on launchers that report it).
        private var pageOffset = 0.5f

        // A double tap on an empty spot of the home screen: two taps close together in time and place.
        private var lastTapAt = 0L
        private var lastTapX = 0
        private var lastTapY = 0

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            QuoteTypefaces.init(this@QuoteWallpaperService)
            super.onCreate(surfaceHolder)
            prefs.registerListener(this)
            val filter = android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_USER_PRESENT)
                addAction(android.content.Intent.ACTION_SCREEN_OFF)
            }
            runCatching { registerReceiver(lockChange, filter) }
        }

        override fun onDestroy() {
            unplan()
            prefs.unregisterListener(this)
            runCatching { unregisterReceiver(lockChange) }
            super.onDestroy()
        }

        override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) {
            if (xStep <= 0f || xStep >= 1f) return
            pageOffset = xOffset
            rouse()
            if (visible) { unplan(); handler.post(frame) }
        }

        override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: android.os.Bundle?, resultRequested: Boolean): android.os.Bundle? {
            rouse()
            // A tap on Evey is for her, and never half of a double tap.
            if ((action == WallpaperManager_COMMAND_TAP || action == COMMAND_LOCK_TAP) && touchPicture(x.toFloat(), y.toFloat())) {
                SketchArt.untouch(theme)
                lastTapAt = 0L
                return super.onCommand(action, x, y, z, extras, resultRequested)
            }
            if (action == WallpaperManager_COMMAND_TAP && prefs.wallpaperDoubleTap && onHome()) {
                val now = SystemClock.uptimeMillis()
                val slop = 48 * resources.displayMetrics.density
                if (now - lastTapAt < 350 && kotlin.math.abs(x - lastTapX) < slop && kotlin.math.abs(y - lastTapY) < slop) {
                    lastTapAt = 0L
                    // The same as Next on the notification, so the lock screen and widgets follow.
                    sendBroadcast(android.content.Intent(this@QuoteWallpaperService, NextQuoteReceiver::class.java))
                } else {
                    lastTapAt = now; lastTapX = x; lastTapY = y
                }
            }
            return super.onCommand(action, x, y, z, extras, resultRequested)
        }

        /** A finger at [x], [y] on the screen, for a picture that feels one; undoes the drift and the panel of [draw]. */
        private fun touchPicture(x: Float, y: Float): Boolean {
            if (!visible || !moving() || !SketchArt.touchable(theme)) return false
            if (panelled()) {
                val pw = minOf(width, (height * PANEL_ASPECT).toInt()).coerceAtLeast(1)
                return SketchArt.touch(theme, x - (width - pw) / 2f, y, pw.toFloat(), height.toFloat())
            }
            val drift = if (onHome()) (0.5f - pageOffset) * width * 0.06f else 0f
            val cx = width / 2f
            val cy = height / 2f
            return if (drift == 0f) SketchArt.touch(theme, x, y, width.toFloat(), height.toFloat())
            else SketchArt.touch(theme, (x - cx) / 1.07f + cx - drift, (y - cy) / 1.07f + cy, width.toFloat(), height.toFloat())
        }

        private var rubFromX = 0f
        private var rubFromY = 0f
        private var rubbing = false

        /**
         * Strokes, as well as taps: only once she is already enjoying a tap or two, so swiping between home pages or
         * pressing an icon over her never counts as petting.
         */
        override fun onTouchEvent(event: android.view.MotionEvent) {
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { rubFromX = event.x; rubFromY = event.y; rubbing = false }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val far = kotlin.math.hypot(event.x - rubFromX, event.y - rubFromY) > 12 * resources.displayMetrics.density
                    if ((rubbing || far) && SketchArt.engaged(theme) && touchPicture(event.x, event.y)) rubbing = true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> { if (rubbing) SketchArt.untouch(theme); rubbing = false }
            }
            super.onTouchEvent(event)
        }

        private var feeling = false

        /** Asks for finger movements only while the picture can feel them. */
        private fun checkTouch() {
            val want = moving() && SketchArt.touchable(theme)
            if (want != feeling) { feeling = want; setTouchEventsEnabled(want) }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (!visible && rubbing) { SketchArt.untouch(theme); rubbing = false }
            if (visible) { shownAt = SystemClock.uptimeMillis(); rouse(); draw() } else unplan()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            draw()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            canvases.renewed()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            unplan()
            canvases.gone()
            super.onSurfaceDestroyed(holder)
        }

        // A new quote, theme or style redraws straight away.
        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            if (key == "night_light") nightCheckedAt = Long.MIN_VALUE / 2
            if (visible) {
                unplan()
                handler.post(frame)
            }
        }

        // Battery saver or "remove animations" holds it still; checked every few seconds, not every frame.
        private var motionAllowed = true
        private var motionCheckedAt = 0L
        private fun motionAllowed(): Boolean {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - motionCheckedAt > 5_000) {
                motionAllowed = Motion.allowed(this@QuoteWallpaperService)
                motionCheckedAt = now
            }
            return motionAllowed
        }

        private var nightCheckedAt = -60_000L
        private var nightCached = false

        /** Whether Dim at night is on and it is night, checked at most once a minute. */
        private fun nightNow(now: Long): Boolean {
            if (now - nightCheckedAt > 60_000) {
                nightCached = NightLight.now(prefs)
                nightCheckedAt = now
            }
            return nightCached
        }

        private fun moving() = !stillOnly && prefs.animateBackground && theme.motionLabel != null && motionAllowed() &&
            when (prefs.wallpaperMotion) { "still" -> false; "lock" -> !onHome(); else -> true }

        private fun draw(nanos: Long = System.nanoTime()) {
            if (width == 0 || height == 0) return
            val holder = surfaceHolder
            val canvas = canvases.lock(
                usable = { holder.surface?.isValid == true },
                hardware = { holder.lockHardwareCanvas() },
                software = { holder.lockCanvas() },
            )
            if (canvas == null) {
                // The surface wasn't ready for this frame: try again shortly, so the picture never stays frozen.
                unplan()
                if (visible && canvases.live) handler.postDelayed(frame, MISSED_MS)
                return
            }
            var fading = false
            val whole = canvas.saveCount
            try {
                val now = SystemClock.elapsedRealtime()
                val night = nightNow(now)
                val dt = ((nanos - lastFrame) / 1e9f).coerceIn(0f, 0.1f)
                clock += dt * prefs.motionSpeed * (if (night) NightLight.SLOW else 1f) * rate(dt)
                lastFrame = nanos
                val t = clock
                // A gentle drift with the home pages: up to 3% of the width either way.
                val drift = if (onHome() && !panelled()) (0.5f - pageOffset) * width * 0.06f else 0f
                if (drift != 0f) { canvas.save(); canvas.scale(1.07f, 1.07f, width / 2f, height / 2f); canvas.translate(drift, 0f) }
                if (panelled()) drawPanelled(canvas, t) else drawScene(canvas, t)
                if (drift != 0f) canvas.restore()
                // Dim at night: a warm, dark veil over the picture, under the quote.
                if (night && theme != AppTheme.BLACK) canvas.drawColor(NightLight.VEIL)
                if (!onHome()) drawShade(canvas)
                val quoted = prefs.showsQuoteOn(theme) && !(onHome() && prefs.wallpaperHome == "none")
                fading = quoted && drawQuote(canvas)
                if (mayVisit) { mayVisit = false; inviteVincent(quoted) }
            } catch (e: Exception) {
                // One frame that goes wrong must never close the app, which shares this process.
                android.util.Log.w("QuoteWallpaper", "frame", e)
                canvas.restoreToCount(whole)
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
            checkColors()
            checkTouch()
            unplan()
            // Still themes draw only when something changes, plus the few frames of a quote's fade.
            val resting = pace?.resting == true && SystemClock.uptimeMillis() - awakeAt > 5_000
            if (visible && ((moving() && !resting) || fading || waking() || (theme == AppTheme.SPACE && space.waiting))) plan()
        }

        /** The soft shade that keeps the lock screen's clock readable on busy or pale skies. */
        private fun drawShade(canvas: Canvas) = WallpaperPlace.drawShade(canvas, width, height, theme)

        /** Where the quote goes on the lock screen: the place chosen in the settings, or the best one for this picture. */
        private fun lockPosition(): Float = prefs.wallpaperQuotePosition.let { if (it > 0f) it else WallpaperPlace.quoteSpot(theme) }

        /** The theme's artwork at the current [width] x [height]. */
        private fun drawScene(canvas: Canvas, t: Float) {
            if (!stillOnly) noticeNewQuote()
            val wake = wakeU()
            when (theme) {
                AppTheme.BLACK -> canvas.drawColor(android.graphics.Color.BLACK)
                AppTheme.AURORA -> (if (stillOnly) AuroraArt(this@QuoteWallpaperService) else aurora).draw(canvas, width.toFloat(), height.toFloat(), t, prefs.auroraIntensity, wake, moving())
                AppTheme.PINKFLIES -> ButterflyArt.draw(canvas, width.toFloat(), height.toFloat(), if (moving()) t else 3f, resources.displayMetrics.density)
                AppTheme.BUTTERFLY, AppTheme.ONE_LINE, AppTheme.CYANOTYPE, AppTheme.PUPPETS, AppTheme.NEON, AppTheme.WOODCUT, AppTheme.ENGRAVING, AppTheme.DECO, AppTheme.MANUSCRIPT, AppTheme.RISO, AppTheme.SUNSET, AppTheme.INK_WASH, AppTheme.FIREFLY_SHAPES, AppTheme.WIND, AppTheme.GLASS, AppTheme.WOODBLOCK, AppTheme.LIGHTBOX,
                AppTheme.BOOKSHOP, AppTheme.ATTIC, AppTheme.MOORS, AppTheme.RABBIT_HOLE, AppTheme.STUDY, AppTheme.SECRET_GARDEN, AppTheme.WIZARD, AppTheme.EVEY, AppTheme.MELTING, AppTheme.NIGHT_DRIVE, AppTheme.TERMINAL, AppTheme.CHAKRA, AppTheme.LOTUS, AppTheme.OM, AppTheme.ASHRAM, AppTheme.YANTRA, AppTheme.L_BAR,
            AppTheme.NIGHT_TRAIN, AppTheme.LIGHTHOUSE, AppTheme.ORRERY, AppTheme.WHALE, AppTheme.MORNING, AppTheme.CRANES, AppTheme.WORDS, AppTheme.AFFIRM, AppTheme.YOU_ARE, AppTheme.IRON_HOUR,
            AppTheme.PAPA_BOIS, AppTheme.LA_DIABLESSE, AppTheme.SOUCOUYANT, AppTheme.DIVALI, AppTheme.HAVEN, AppTheme.LIBRARY -> {
                    SketchArt.attach(this@QuoteWallpaperService)
                    SketchArt.draw(theme, canvas, width.toFloat(), height.toFloat(), if (moving()) (if (theme == AppTheme.EVEY) eveyFrom + t else t) else null, wake)
                }
                AppTheme.WATER -> drawWater(canvas, t)
                AppTheme.DROP -> drawDrop(canvas, t)
                AppTheme.JELLY -> drawJelly(canvas, t)
                AppTheme.RAIN -> drawRain(canvas, t, night = false)
                AppTheme.RAIN_NIGHT -> drawRain(canvas, t, night = true)
                AppTheme.NOOK -> NookArt.draw(canvas, width.toFloat(), height.toFloat(), if (moving()) t else 4f, resources.displayMetrics.density)
                AppTheme.SNOW, AppTheme.CANDLE, AppTheme.FIREFLIES, AppTheme.LAVENDER, AppTheme.CLOUDS, AppTheme.WAVES, AppTheme.BAMBOO, AppTheme.ZEN, AppTheme.BOOK, AppTheme.BLOSSOM, AppTheme.MOUNTAINS, AppTheme.LANTERNS, AppTheme.LEAVES, AppTheme.SEA, AppTheme.P_TETONS, AppTheme.P_MAROON, AppTheme.P_BIGSUR, AppTheme.P_MONUMENT, AppTheme.P_LAKEDUSK, AppTheme.P_AUTUMN, AppTheme.P_SNOW, AppTheme.P_SUNFLOWERS, AppTheme.P_PLAINS, AppTheme.L_BLOSSOM, AppTheme.L_LANTERNS, AppTheme.L_MEADOW, AppTheme.L_CANDLE, AppTheme.L_SPACE, AppTheme.L_KISS -> {
                    CalmArt.attach(this@QuoteWallpaperService)
                    runCatching { CalmArt.draw(theme, canvas, width.toFloat(), height.toFloat(), if (moving()) t else CalmArt.stillTime(theme), resources.displayMetrics.density) }
                        .onFailure { CalmArt.reset() }
                }
                AppTheme.VITRUVIAN -> {
                    drawCover(canvas, bitmap(R.drawable.vitruvian))
                    if (moving()) {
                        val glow = bitmap(R.drawable.vitruvian_glow)
                        val a = 0.335f + 0.215f * kotlin.math.sin(t * 2f * PI.toFloat() / 9f)
                        canvas.drawBitmap(glow, coverMatrix(glow), Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (a * 255).toInt() })
                    }
                }
                AppTheme.SPACE ->
                    if (stillOnly) SpaceArt(this@QuoteWallpaperService).draw(canvas, width.toFloat(), height.toFloat(), 40f, SpaceTrip.Leg(0f, -9, 0L), moving = false)
                    else space.draw(canvas, width.toFloat(), height.toFloat(), t, SpaceTrip.load(prefs), moving(), if (onHome()) 0f else NAME_AT, shownAt, SkyPace.steady(), lane = SpaceArt.LANE_LOCK)
                else -> if (StarryArt.tall(width.toFloat(), height.toFloat())) {
                    (if (stillOnly) StarryArt(this@QuoteWallpaperService) else starry).draw(canvas, width.toFloat(), height.toFloat(), t, if (moving()) StarryStars.progress(wakeStart) else -1f, moving())
                } else drawStarry(canvas, t * 2f * PI.toFloat() / 6f)
            }
            // The painted, photographed and shader scenes play their wake on top (the drawn scenes play their own).
            if (wake >= 0f) WakeArt.draw(theme, canvas, width.toFloat(), height.toFloat(), wake, t, resources.displayMetrics.density)
            if (!stillOnly) drawVisit(canvas)
        }

        // ---- landscape -----------------------------------------------------------------------

        /** Most scenes are painted for a tall screen; on a wide one they sit in a centred panel. */
        private fun panelled() = width > height && theme !in FULL_WIDTH

        private var sideKey = ""
        private var side: Bitmap? = null
        private var stillOnly = false

        /**
         * A wide screen: the live scene in a centred, phone-shaped panel, and either side a soft, dimmed,
         * blurred copy of the same scene (a still, painted once), so the screen is filled without
         * stretching or cropping the artwork.
         */
        private fun drawPanelled(canvas: Canvas, t: Float) {
            val fullW = width
            val fullH = height
            val pw = minOf(fullW, (fullH * PANEL_ASPECT).toInt()).coerceAtLeast(1)
            val left = (fullW - pw) / 2f
            val blurred = sideImage(pw, fullH)
            if (blurred != null) {
                val s = max(fullW / blurred.width.toFloat(), fullH / blurred.height.toFloat())
                val m = Matrix().apply { setScale(s, s); postTranslate((fullW - blurred.width * s) / 2f, (fullH - blurred.height * s) / 2f) }
                canvas.drawBitmap(blurred, m, paint)
                canvas.drawColor(0x73000000)
            } else {
                canvas.drawColor(android.graphics.Color.BLACK)
            }
            canvas.save()
            canvas.clipRect(left, 0f, left + pw, fullH.toFloat())
            canvas.translate(left, 0f)
            width = pw
            try {
                drawScene(canvas, t)
            } finally {
                width = fullW
                canvas.restore()
            }
            // A soft shadow where the panel meets the blurred sides.
            val edge = 18f * resources.displayMetrics.density
            val shade = Paint()
            shade.shader = android.graphics.LinearGradient(left - edge, 0f, left, 0f, 0x00000000, 0x55000000, Shader.TileMode.CLAMP)
            canvas.drawRect(left - edge, 0f, left, fullH.toFloat(), shade)
            shade.shader = android.graphics.LinearGradient(left + pw, 0f, left + pw + edge, 0f, 0x55000000, 0x00000000, Shader.TileMode.CLAMP)
            canvas.drawRect(left + pw, 0f, left + pw + edge, fullH.toFloat(), shade)
        }

        /** The scene as a still, painted small in software and shrunk further, which blurs it when drawn large. */
        private fun sideImage(pw: Int, ph: Int): Bitmap? {
            val key = "${theme.key}:$pw:$ph:${prefs.auroraIntensity}"
            if (key == sideKey) side?.let { return it }
            val sw = 160
            val sh = (sw * ph / pw.toFloat()).toInt().coerceAtLeast(1)
            val small = runCatching { Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return null
            val savedW = width
            val savedH = height
            width = sw
            height = sh
            stillOnly = true
            try {
                runCatching { drawScene(Canvas(small), CalmArt.stillTime(theme)) }
            } finally {
                stillOnly = false
                width = savedW
                height = savedH
            }
            val tiny = Bitmap.createScaledBitmap(small, 12, (12f * sh / sw).toInt().coerceAtLeast(1), true)
            small.recycle()
            side = tiny
            sideKey = key
            return tiny
        }

        private fun bitmap(id: Int): Bitmap = bitmaps.getOrPut(id) { BitmapFactory.decodeResource(resources, id) }

        /** Scale to cover the screen, centred horizontally and anchored at the top. */
        private fun coverMatrix(b: Bitmap): Matrix {
            val s = max(width / b.width.toFloat(), height / b.height.toFloat())
            // Anchored at the top on a tall screen; centred when the picture is cropped top and bottom.
            val ty = if (width > height) (height - b.height * s) / 2f else 0f
            return Matrix().apply { setScale(s, s); postTranslate((width - b.width * s) / 2f, ty) }
        }

        private fun drawCover(canvas: Canvas, b: Bitmap) {
            canvas.drawBitmap(b, coverMatrix(b), paint)
        }

        // The scene wakes on every third new quote (see QuoteWake): straight away if it changes while this is on
        // screen (a double-tap, the notification or the widget), otherwise the next time it is seen.
        private var wakeQuote: String? = null
        private var wakeStart = 0L

        private fun noticeNewQuote() {
            val text = prefs.currentText
            if (text != null && theme == AppTheme.SPACE) SpaceTrip.arrive(this@QuoteWallpaperService, prefs, text)
            if (wakeQuote != null && text != wakeQuote) rouse()
            if (wakeQuote != null && text != wakeQuote && visible) {
                if (QuoteWake.counts(prefs, "wallpaper")) wakeStart = SystemClock.uptimeMillis()
                mayVisit = true
            }
            wakeQuote = text
        }

        // Now and then a new quote brings Van Gogh too (see VincentVisits). It is settled once the quote is drawn,
        // when it is known where the card sits, so that he can keep clear of it.
        private var mayVisit = false
        private var visit: VincentVisits.Visit? = null
        private var cardTop = 0f
        private var cardBottom = 0f

        private fun inviteVincent(quoted: Boolean) {
            visit = null
            val on = theme
            if (!moving() || width > height || !VincentVisits.calls(on)) return
            val up = (if (quoted) VincentVisits.room(on, cardTop / height, cardBottom / height) else 0f) ?: return
            if (VincentVisits.chance(prefs, prefs.currentText ?: return)) visit = VincentVisits.Visit(on, SystemClock.uptimeMillis(), up)
        }

        private fun drawVisit(canvas: Canvas) {
            val v = visit ?: return
            val u = VincentVisits.progress(v)
            if (u < 0f || v.theme != theme || !moving()) { visit = null; return }
            VincentVisits.draw(this@QuoteWallpaperService, v.theme, canvas, width.toFloat(), height.toFloat(), u, v.up)
        }

        /** Seconds into the current wake, or -1: never for a still scene or a still picture. */
        private fun wakeU(): Float = if (moving()) QuoteWake.progress(wakeStart) else -1f

        /** Whether a wake is still playing, so frames keep coming. */
        private fun waking() = wakeU() >= 0f

        private fun drawStarry(canvas: Canvas, time: Float) {
            val b = bitmap(R.drawable.starry_night)
            if (moving() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated && !swirlFailed) {
                // A graphics driver that refuses the shader leaves the still painting, never a crash.
                val shader = swirl ?: runCatching { RuntimeShader(SWIRL_SHADER) }.getOrNull()?.also { swirl = it }
                if (shader == null) { swirlFailed = true; drawCover(canvas, b); return }
                val cover = coverMatrix(b)
                val image = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(cover) }
                shader.setInputShader("image", image)
                // Only the sky turns: the mask (half size) keeps the cypress, hills and village still.
                val mask = bitmap(R.drawable.starry_sky)
                val sky = BitmapShader(mask, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(Matrix(cover).apply { preScale(b.width / mask.width.toFloat(), b.height / mask.height.toFloat()) })
                }
                shader.setInputShader("sky", sky)
                val s = max(width / b.width.toFloat(), height / b.height.toFloat())
                val iw = b.width * s
                val ih = b.height * s
                val tx = (width - iw) / 2f
                val ty = if (width > height) (height - ih) / 2f else 0f
                shader.setFloatUniform("time", time)
                shader.setFloatUniform("k", 900f / ih)
                shader.setFloatUniform("c0", tx + 0.47f * iw, ty + 0.36f * ih, 0.167f * ih, 0.38f)
                shader.setFloatUniform("c1", tx + 0.30f * iw, ty + 0.20f * ih, 0.067f * ih, 0.5f)
                shader.setFloatUniform("c2", tx + 0.62f * iw, ty + 0.12f * ih, 0.061f * ih, 0.5f)
                val u = StarryStars.progress(wakeStart)
                shader.setFloatUniform("stars", StarryStars.uniform(u, tx, ty, iw, ih, width.toFloat()))
                val p = Paint().apply { this.shader = shader }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
                StarryStars.drawRings(canvas, u, tx, ty, iw, ih, width.toFloat())
            } else {
                drawCover(canvas, b)
            }
        }

        private var rainShader: RuntimeShader? = null
        private var rainShaderFailed = false
        private var rainScene: BitmapShader? = null
        private var rainFog: BitmapShader? = null
        private var rainNight: Boolean? = null

        /** Rain on the glass on the GPU (Android 13+, hardware canvas); otherwise the still picture. */
        private fun drawRain(canvas: Canvas, t: Float, night: Boolean) {
            val shader = if (moving() && !rainShaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated) {
                rainShader ?: runCatching { RuntimeShader(RainArt.SHADER) }.getOrNull().also {
                    rainShader = it
                    rainShaderFailed = it == null
                }
            } else {
                null
            }
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (rainNight != night) {
                    rainScene = null
                    rainFog = null
                    rainNight = night
                }
                val scene = bitmap(if (night) R.drawable.rain_night_scene else R.drawable.rain_scene)
                val sceneShader = rainScene ?: BitmapShader(scene, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).also { rainScene = it }
                val fogShader = rainFog ?: BitmapShader(
                    bitmap(if (night) R.drawable.rain_night_fog else R.drawable.rain_fog), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP,
                ).also { rainFog = it }
                RainArt.bind(
                    shader, sceneShader, fogShader, scene.width, scene.height, width.toFloat(), height.toFloat(), t,
                    streaks = if (night) 0f else 1f, lensLift = if (night) 0.6f else 0f,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.shader = shader })
            } else {
                drawCover(canvas, bitmap(if (night) R.drawable.rain_night_still else R.drawable.rain_still))
            }
        }

        private var dropShader: RuntimeShader? = null
        private var dropShaderFailed = false

        /** A single drop on the GPU (Android 13+, hardware canvas); otherwise the still picture. */
        private fun drawDrop(canvas: Canvas, t: Float) {
            val shader = if (moving() && !dropShaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated) {
                dropShader ?: runCatching { RuntimeShader(DropArt.SHADER) }.getOrNull().also {
                    dropShader = it
                    dropShaderFailed = it == null
                }
            } else {
                null
            }
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("res", width.toFloat(), height.toFloat())
                shader.setFloatUniform("time", t % 3600f)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.shader = shader })
            } else {
                drawCover(canvas, bitmap(R.drawable.drop_still))
            }
        }

        private var jellyShader: RuntimeShader? = null
        private var jellyShaderFailed = false

        /** The lone jellyfish on the GPU (Android 13+, hardware canvas); otherwise the still, whole and centred in the dark. */
        private fun drawJelly(canvas: Canvas, t: Float) {
            val shader = if (moving() && !jellyShaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated) {
                jellyShader ?: runCatching { RuntimeShader(JellyArt.SHADER) }.getOrNull().also {
                    jellyShader = it
                    jellyShaderFailed = it == null
                }
            } else {
                null
            }
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("res", width.toFloat(), height.toFloat())
                shader.setFloatUniform("time", t % 3600f)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.shader = shader })
            } else if (width > height) {
                // The wallpaper is full width in landscape: fit the tall still by height on matching dark water.
                val still = bitmap(R.drawable.jelly_still)
                canvas.drawColor(0xFF02060D.toInt())
                val s = height / still.height.toFloat()
                val dw = still.width * s
                val left = (width - dw) / 2f
                canvas.drawBitmap(still, null, android.graphics.RectF(left, 0f, left + dw, height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                drawCover(canvas, bitmap(R.drawable.jelly_still))
            }
        }

        private var waterShader: RuntimeShader? = null
        private var waterShaderFailed = false

        /** Moving water on the GPU (Android 13+, hardware canvas); otherwise the still picture. */
        private fun drawWater(canvas: Canvas, t: Float) {
            val shader = if (moving() && !waterShaderFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && canvas.isHardwareAccelerated) {
                waterShader ?: runCatching { RuntimeShader(WaterArt.SHADER) }.getOrNull().also {
                    waterShader = it
                    waterShaderFailed = it == null
                }
            } else {
                null
            }
            if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                shader.setFloatUniform("res", width.toFloat(), height.toFloat())
                shader.setFloatUniform("time", t % WaterArt.LOOP_SECONDS)
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.shader = shader })
            } else {
                drawCover(canvas, bitmap(R.drawable.water))
            }
        }

        private val repo by lazy { QuoteRepository(this@QuoteWallpaperService, prefs) }

        // The quote card is laid out once per quote (and style, size, theme) and recorded as a picture;
        // each frame just replays it. When the quote changes, the old card fades into the new one.
        private var card: Picture? = null
        private var cardKey = ""
        private var cardText = ""
        private var oldCard: Picture? = null
        private var fadeStart = 0L

        /** Draws the quote card; returns true while a change of quote is still fading in. */
        private fun drawQuote(canvas: Canvas): Boolean {
            val quote = repo.current() ?: return false
            val metrics = resources.displayMetrics
            // Behind the apps the quote is smaller and near the top, where app icons don't cover it.
            val home = onHome() && prefs.wallpaperHome == "top"
            val position = if (home) 0.2f else lockPosition()
            val textScale = if (home) 0.82f else 1f
            val key = listOf(quote.text, quote.byline, width, height, theme.key, prefs.style, prefs.cardOpacity,
                position, textScale, prefs.cardSoftness, metrics.density, resources.configuration.fontScale).joinToString("|")
            val now = SystemClock.elapsedRealtime()
            if (key != cardKey || card == null) {
                val picture = Picture()
                val rec = picture.beginRecording(width, height)
                // On the wallpaper an idea shows its name and text; the explanation would crowd the screen.
                val body = quote.title?.let { "$it\n\n${quote.shownText}" }
                QuoteArt.drawQuoteCard(
                    rec, width, height, metrics.density, android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 1f, metrics) * textScale, theme, prefs.style,
                    quote.text, quote.byline, prefs.cardOpacity, position, prefs.cardSoftness,
                    body = body, onCard = { cardTop = it.top; cardBottom = it.bottom },
                )
                picture.endRecording()
                // Only a new quote fades; a change of size, style or screen simply redraws.
                if (card != null && cardText.isNotEmpty() && cardText != quote.text && visible) {
                    oldCard = card
                    fadeStart = now
                } else {
                    oldCard = null
                }
                card = picture
                cardKey = key
                cardText = quote.text
            }
            val f = if (oldCard == null) 1f else ((now - fadeStart) / CARD_FADE_MS).coerceIn(0f, 1f)
            val eased = f * f * (3f - 2f * f)
            oldCard?.let { old ->
                if (eased < 1f) {
                    canvas.saveLayerAlpha(null, ((1f - eased) * 255).toInt())
                    canvas.drawPicture(old)
                    canvas.restore()
                }
            }
            card?.let { c ->
                if (eased >= 1f) {
                    canvas.drawPicture(c)
                } else {
                    canvas.saveLayerAlpha(null, (eased * 255).toInt())
                    canvas.drawPicture(c)
                    canvas.restore()
                }
            }
            if (f >= 1f) oldCard = null
            return oldCard != null
        }

        // ---- colours for the system ----------------------------------------------------------

        private var colorsTheme: AppTheme? = null
        private var colorsDark = false

        /**
         * Tells Android the wallpaper's colours (from a small still of the scene), so the lock-screen
         * clock and the status icons pick dark text on light themes and light text on dark ones.
         */
        override fun onComputeColors(): WallpaperColors? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
            val sw = 108
            val sh = if (width > 0 && height > 0) (sw * height / width.toFloat()).toInt().coerceIn(60, 400) else 234
            val small = runCatching { Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888) }.getOrNull() ?: return null
            val savedW = width
            val savedH = height
            width = sw
            height = sh
            stillOnly = true
            try {
                runCatching { drawScene(Canvas(small), CalmArt.stillTime(theme)) }
            } finally {
                stillOnly = false
                width = savedW
                height = savedH
            }
            val light = WallpaperPlace.darkClock(theme)
            // Android's own guess gives some pale pictures a white clock, which can't be read on them. Newer versions
            // let us say so outright; for older ones the sample is paled until the guess comes out right.
            if (light && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Canvas(small).drawColor(0x99FFFFFF.toInt())
            val colors = runCatching { WallpaperColors.fromBitmap(small) }.getOrNull().also { small.recycle() } ?: return null
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return colors
            val dark = WallpaperColors.HINT_SUPPORTS_DARK_TEXT
            val hints = if (light) dark else colors.colorHints and dark.inv()
            return WallpaperColors(colors.primaryColor, colors.secondaryColor, colors.tertiaryColor, hints)
        }

        /** Asks Android to read the colours again when the theme changes, or its picture turns from pale to dark. */
        private fun checkColors() {
            val t = theme
            val dark = WallpaperPlace.darkClock(t)
            if (t != colorsTheme || dark != colorsDark) {
                colorsTheme = t
                colorsDark = dark
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) runCatching { notifyColorsChanged() }
            }
        }
    }
}
