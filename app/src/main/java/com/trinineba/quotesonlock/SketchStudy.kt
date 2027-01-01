package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs

/**
 * "Baker Street study": a Victorian sitting room on a foggy night, drawn from Conan Doyle's stories. A fire in the
 * grate, a violin left on the armchair, letters pinned to the mantel with a knife, an oil lamp and a bubbling
 * chemistry set on the desk, gaslight in the fog outside and, now and then, a hansom cab going by.
 */
internal class StudyScene : SketchScene() {
    override fun wake(k: Sk, u: Float, t: Float) = studyWake(k, u)

    override val still = 4f

    private val wx0 = 560f
    private val wx1 = 1000f
    private val wy0 = 250f
    private val wy1 = 1060f

    // the hearth, the floor and the chair stand high enough to clear the app's tab bar; the chair sits a little further back
    private val hearth = -70f
    private val chair = -50f

    private var r = Rnd(29)

    private fun outside(o: Sk) {
        r = Rnd(29)
        o.fs(o.lin(0f, wy0, 0f, wy1, 0f to hex(0x1a2228), 1f to hex(0x2e3a3c))); o.fillRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        o.fs(hex(0x141a1e)); o.fillRect(wx0, wy0 + 120f, wx1 - wx0, wy1 - wy0)
        for (i in 0 until 4) for (j in 0 until 3) { o.fs(if (r.f() < 0.4f) rgba(255, 200, 120, .65f) else rgba(30, 40, 44, 1f)); o.fillRect(wx0 + 30f + j * 140f, wy0 + 170f + i * 200f, 70f, 110f) }
        o.fs(hex(0x0e1214)); o.fillRect(820f, 640f, 10f, 420f); o.beginPath(); o.moveTo(796f, 640f); o.lineTo(854f, 640f); o.lineTo(842f, 590f); o.lineTo(808f, 590f); o.fill()
    }

    private fun room(k: Sk) {
        // the room carries on the street's run of random numbers, as in the sketch
        r = Rnd(29); repeat(12) { r.f() }
        // wallpaper: deep green with a faint stripe and a damask dot
        k.fs(hex(0x1c2a22)); k.fillRect(0f, 0f, SW, SH)
        run { var x = 0f; while (x < SW) { k.fs(rgba(0, 0, 0, .18f)); k.fillRect(x, 0f, 24f, 1500f); x += 60f } }
        run { var y = 40f; while (y < 1480f) { var x = 30f + fmod(y / 90f, 2f) * 30f; while (x < SW) { k.fs(rgba(200, 170, 100, .08f)); k.oval(x, y, 8f, 14f); x += 60f }; y += 90f } }
        // V.R. picked out in bullet holes, as the stories tell it
        k.fs(rgba(10, 8, 6, .8f))
        for ((x, y) in listOf(90f to 300f, 105f to 330f, 120f to 360f, 135f to 330f, 150f to 300f, 190f to 300f, 190f to 330f, 190f to 360f, 210f to 300f, 228f to 315f, 210f to 330f, 228f to 360f)) k.dot(x, y, 4f)
        // a gilt-framed painting of a moor, and a shelf of case books
        k.fs(hex(0x8a6a2a)); k.fillRect(70f, 520f, 340f, 270f); k.fs(hex(0xc9a050)); k.fillRect(84f, 534f, 312f, 242f)
        k.fs(k.lin(0f, 550f, 0f, 760f, 0f to hex(0x5a6a70), 1f to hex(0x3a3a2a))); k.fillRect(100f, 550f, 280f, 210f)
        k.fs(hex(0x2a2a1a)); k.beginPath(); k.moveTo(100f, 760f); k.lineTo(100f, 690f); k.quadTo(220f, 640f, 380f, 700f); k.lineTo(380f, 760f); k.fill(); k.fs(hex(0x1a1a14)); k.fillRect(290f, 660f, 30f, 40f)
        k.fs(hex(0x3a2414)); k.fillRect(70f, 1080f, 340f, 16f); bookSpines(k, 76f, 400f, 1080f, r, intArrayOf(hex(0x5a1a1a), hex(0x2a3a2a), hex(0x3a2a1a), hex(0x2a2a4a)), 120f, 40f)
        k.fs(hex(0x3a2414)); k.fillRect(70f, 1260f, 340f, 16f); bookSpines(k, 76f, 400f, 1260f, r, intArrayOf(hex(0x5a1a1a), hex(0x2a3a2a), hex(0x3a2a1a), hex(0x6a5a2a)), 110f, 50f)
        // wainscot
        k.fs(k.lin(0f, 1480f, 0f, 2000f, 0f to hex(0x3a2414), 1f to hex(0x24160c))); k.fillRect(0f, 1480f, SW, 760f); k.fs(hex(0x4a3020)); k.fillRect(0f, 1480f, SW, 16f)
        // window: cut out, sash bars, heavy curtains
        k.clearRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        k.fs(hex(0xe8e0cc)); k.fillRect(wx0 - 20f, wy0 - 20f, wx1 - wx0 + 40f, 20f); k.fillRect(wx0 - 20f, wy1, wx1 - wx0 + 40f, 30f); k.fillRect(wx0 - 20f, wy0, 20f, wy1 - wy0); k.fillRect(wx1, wy0, 20f, wy1 - wy0)
        k.fillRect((wx0 + wx1) / 2f - 7f, wy0, 14f, wy1 - wy0); k.fillRect(wx0, (wy0 + wy1) / 2f - 10f, wx1 - wx0, 20f); k.fillRect(wx0, wy0 + 200f, wx1 - wx0, 6f); k.fillRect(wx0, wy1 - 200f, wx1 - wx0, 6f)
        fun drape(x: Float, w: Float, flip: Boolean) {
            val d = if (flip) -20f else 20f
            k.fs(hex(0x3a0c10)); k.beginPath(); k.moveTo(x, 200f); k.lineTo(x + w + 2f, 200f); k.lineTo(x + w + 2f + d, 1150f); k.lineTo(x, 1150f); k.fill()
            for (i in 0 until 6) {
                k.fs(k.lin(x + i * w / 6f, 0f, x + (i + 1) * w / 6f, 0f, 0f to hex(0x4a1014), 0.5f to hex(0x7a1e22), 1f to hex(0x3a0c10)))
                k.beginPath(); k.moveTo(x + i * w / 6f, 200f); k.lineTo(x + (i + 1) * w / 6f + 2f, 200f); k.lineTo(x + (i + 1) * w / 6f + 2f + d * i / 6f, 1150f); k.lineTo(x + i * w / 6f + d * i / 6f, 1150f); k.fill()
            }
        }
        drape(470f, 130f, false); drape(990f, 110f, true); k.fs(hex(0x5a3a1a)); k.fillRect(440f, 180f, 660f, 26f); k.fs(hex(0xc9a050)); k.dot(440f, 193f, 16f)
        // a writing desk under the window: an oil lamp, papers, and the chemistry corner
        k.fs(hex(0x2a170c)); k.fillRect(600f, 1236f, 22f, 250f); k.fillRect(1010f, 1236f, 22f, 250f); k.fs(hex(0x3a2212)); k.fillRect(622f, 1250f, 388f, 120f)
        for (x in floatArrayOf(640f, 830f)) { k.fs(hex(0x4a2c16)); k.fillRect(x, 1266f, 170f, 88f); k.fs(hex(0xc9a050)); k.dot(x + 85f, 1310f, 6f) }
        k.fs(k.lin(0f, 1200f, 0f, 1240f, 0f to hex(0x6a4022), 1f to hex(0x3a2212))); k.fillRect(580f, 1206f, 470f, 34f)
        k.fs(hex(0xe8dcc0)); k.saved { k.translate(760f, 1200f); k.rotate(-0.05f); k.fillRect(-60f, -6f, 120f, 8f) }; k.fs(hex(0xd8ccb0)); k.saved { k.translate(780f, 1196f); k.rotate(0.08f); k.fillRect(-50f, -6f, 100f, 6f) }
        k.fs(hex(0xb08a3a)); k.oval(650f, 1200f, 40f, 10f); k.fillRect(642f, 1140f, 16f, 60f); k.oval(650f, 1132f, 34f, 26f)
        k.fs(rgba(255, 236, 190, .75f)); k.beginPath(); k.moveTo(636f, 1106f); k.quadTo(620f, 1080f, 640f, 1040f); k.lineTo(660f, 1040f); k.quadTo(680f, 1080f, 664f, 1106f); k.fill()
        k.fs(hex(0x1a1410)); k.fillRect(870f, 1196f, 90f, 10f); k.fillRect(908f, 1060f, 6f, 140f); k.fillRect(886f, 1110f, 60f, 5f)
        k.fs(rgba(190, 220, 210, .55f)); k.dot(916f, 1140f, 28f); k.ss(rgba(190, 220, 210, .7f)); k.lw = 7f; k.beginPath(); k.moveTo(930f, 1120f); k.quadTo(980f, 1080f, 1010f, 1150f); k.stroke()
        k.fs(rgba(80, 170, 110, .75f)); k.beginPath(); k.arc(916f, 1148f, 22f, 0f, PIF); k.fill()
        k.fs(rgba(190, 210, 220, .5f)); k.beginPath(); k.moveTo(818f, 1204f); k.lineTo(852f, 1204f); k.lineTo(840f, 1150f); k.lineTo(840f, 1120f); k.lineTo(830f, 1120f); k.lineTo(830f, 1150f); k.closePath(); k.fill()
        k.fs(rgba(170, 60, 60, .75f)); k.beginPath(); k.moveTo(822f, 1204f); k.lineTo(848f, 1204f); k.lineTo(843f, 1180f); k.lineTo(827f, 1180f); k.fill()
        k.fs(hex(0x4a2c16)); k.fillRect(960f, 1170f, 76f, 8f); k.fillRect(960f, 1196f, 76f, 8f)
        intArrayOf(rgba(90, 140, 200, .8f), rgba(220, 180, 60, .8f), rgba(170, 60, 60, .8f), rgba(190, 220, 210, .5f)).forEachIndexed { i, col -> k.fs(rgba(200, 220, 220, .4f)); k.fillRect(966f + i * 18f, 1140f, 10f, 62f); k.fs(col); k.fillRect(966f + i * 18f, 1176f, 10f, 26f) }
        // fireplace and mantel, set low so the fire shows below the quote card
        k.saved {
            k.translate(0f, hearth)
            k.fs(hex(0x2a2420)); k.fillRect(40f, 1520f, 500f, 560f); k.fs(k.lin(0f, 1500f, 0f, 2080f, 0f to hex(0x9a8e7e), 1f to hex(0x6a5e52))); k.fillRect(40f, 1520f, 70f, 560f); k.fillRect(470f, 1520f, 70f, 560f); k.fillRect(40f, 1520f, 500f, 70f)
            k.fs(hex(0xa89c8a)); k.fillRect(10f, 1490f, 560f, 34f); k.fs(rgba(0, 0, 0, .3f)); k.fillRect(10f, 1524f, 560f, 10f)
            k.fs(hex(0x0c0806)); k.beginPath(); k.moveTo(130f, 2080f); k.lineTo(130f, 1700f); k.quadTo(290f, 1600f, 450f, 1700f); k.lineTo(450f, 2080f); k.fill()
            k.fs(hex(0x1a1a1a)); k.fillRect(170f, 1960f, 240f, 20f); for (i in 0 until 6) k.fillRect(180f + i * 44f, 1900f, 8f, 60f)
            // on the mantel: letters pinned with a knife, a pipe, a slipper and a clock
            k.fs(hex(0xe8dcc0)); k.saved { k.translate(470f, 1440f); k.rotate(0.08f); k.fillRect(-40f, -30f, 80f, 56f); k.fs(hex(0xd8ccb0)); k.fillRect(-30f, -40f, 70f, 50f); k.fs(hex(0x9a9a98)); k.fillRect(-4f, -60f, 8f, 70f); k.fs(hex(0x3a2a1a)); k.fillRect(-6f, -100f, 12f, 44f) }
            k.fs(hex(0x2a1a10)); k.oval(300f, 1470f, 70f, 18f); k.fs(hex(0x7a1e22)); k.beginPath(); k.moveTo(240f, 1490f); k.quadTo(250f, 1440f, 330f, 1450f); k.lineTo(360f, 1490f); k.fill()
            k.ss(hex(0x3a2416)); k.lw = 12f; k.cap = Paint.Cap.ROUND; k.beginPath(); k.moveTo(110f, 1470f); k.quadTo(160f, 1480f, 190f, 1450f); k.stroke(); k.fs(hex(0x3a2416)); k.fillRect(176f, 1430f, 28f, 34f)
            k.fs(hex(0x3a2416)); rrect(k, 380f, 1360f, 60f, 130f, 20f); k.fs(hex(0xe8dcc0)); k.dot(410f, 1400f, 20f)
            // floor and a Persian rug
            k.fs(k.lin(0f, 2080f, 0f, SH, 0f to hex(0x2a1a10), 1f to hex(0x120a06))); k.fillRect(0f, 2080f, SW, SH - 2080f - hearth)
            k.fs(hex(0x5a1a1e)); k.beginPath(); k.moveTo(140f, 2140f); k.lineTo(1080f, 2140f); k.lineTo(1080f, SH - hearth); k.lineTo(40f, SH - hearth); k.fill(); k.ss(hex(0xc9a050)); k.lw = 4f; k.line(170f, 2165f, 1080f, 2165f)
            for (i in 0 until 12) { k.fs(if (i % 2 == 1) hex(0x1e2a4a) else hex(0xc9a050)); k.beginPath(); k.moveTo(220f + i * 80f, 2230f); k.lineTo(250f + i * 80f, 2260f); k.lineTo(220f + i * 80f, 2290f); k.lineTo(190f + i * 80f, 2260f); k.fill() }
            // the armchair, and the violin left on it
            k.save(); k.translate(0f, chair)
            k.fs(k.lin(600f, 0f, 1060f, 0f, 0f to hex(0x4a1416), 0.5f to hex(0x7a2226), 1f to hex(0x3a0e10)))
            rrect4(k, 640f, 1560f, 400f, 420f, 80f, 80f, 10f, 10f); k.fill(); rrect(k, 590f, 1840f, 110f, 300f, 40f); rrect(k, 990f, 1840f, 90f, 300f, 40f)
            k.fs(hex(0x5a181a)); k.fillRect(680f, 1950f, 340f, 160f); k.fs(hex(0x2a0a0a)); k.fillRect(640f, 2110f, 440f, 30f)
            k.fs(rgba(201, 160, 80, .8f)); run { var y = 1600f; while (y < 1960f) { var x = 690f; while (x < 1000f) { k.dot(x + fmod(y / 46f, 2f) * 28f, y, 4f); x += 56f }; y += 46f } }
            k.saved {
                k.translate(840f, 1980f); k.rotate(-0.35f)
                k.fs(k.lin(-90f, 0f, 90f, 0f, 0f to hex(0x6a2a0a), 0.5f to hex(0xb0601a), 1f to hex(0x5a2208)))
                k.beginPath(); k.ellipse(0f, -60f, 62f, 70f, 0f, 0f, 7f); k.ellipse(0f, 70f, 78f, 88f, 0f, 0f, 7f); k.fill(); ell(k, 0f, 6f, 46f, 30f)
                k.fs(hex(0x1a0c04)); k.fillRect(-10f, -240f, 20f, 230f); k.dot(0f, -250f, 18f)
                k.ss(hex(0x1a0c04)); k.lw = 3f; for (x in floatArrayOf(-24f, 24f)) { k.beginPath(); k.moveTo(x, -20f); k.bezTo(x * 1.4f, 0f, x * 0.6f, 20f, x, 40f); k.stroke() }
                k.ss(rgba(230, 220, 200, .6f)); k.lw = 1.2f; var i = -6f; while (i <= 6f) { k.line(i, -240f, i * 1.4f, 120f); i += 4f }
            }
            k.ss(hex(0x3a2010)); k.lw = 6f; k.line(700f, 1900f, 1020f, 2060f)
            k.restore()
            // a magnifying glass on the mantel
            k.ss(hex(0xb08a3a)); k.lw = 8f; k.beginPath(); k.arc(130f, 1452f, 26f, 0f, 7f); k.stroke(); k.fs(rgba(200, 220, 230, .25f)); k.fill(); k.ss(hex(0x2a1a10)); k.lw = 12f; k.line(150f, 1472f, 196f, 1486f)
        }
        // a deerstalker hung by the window
        k.fs(hex(0x6a5a40)); k.beginPath(); k.ellipse(430f, 1010f, 60f, 34f, 0f, PIF, 0f); k.fill(); k.fillRect(370f, 1002f, 120f, 14f)
        k.ss(rgba(40, 30, 20, .6f)); k.lw = 3f; k.cap = Paint.Cap.ROUND; for (i in 0 until 5) k.line(380f + i * 22f, 976f, 390f + i * 22f, 1012f); k.fs(hex(0x3a2a1a)); k.fillRect(426f, 950f, 8f, 26f)
    }

    override fun draw(k: Sk, t: Float) {
        val out = cached("out", SW, SH) { outside(it) }
        val rm = cached("room", SW, SH) { room(it) }
        k.draw(out, 0f, 0f)
        // gaslight in the fog, flickering, and fog drifting down the street
        k.saved {
            k.beginPath(); k.rect(wx0, wy0, wx1 - wx0, wy1 - wy0); k.clip()
            k.op = Op.LIGHTER; glow(k, 825f, 620f, 260f, rgb(255, 200, 120), 0.45f + 0.05f * sinf(t * 7f) * sinf(t * 3.1f)); k.op = Op.OVER
            for (i in 0 until 6) { val x = fmod(t * (14f + i * 4f) + i * 260f, 900f) - 300f + wx0; val y = wy0 + 150f + i * 130f; k.fs(rgba(180, 190, 190, .12f)); k.oval(x, y, 320f, 60f) }
            cab(k, t)
            k.fs(rgba(190, 200, 200, .16f)); k.fillRect(wx0, wy0, wx1 - wx0, wy1 - wy0)
        }
        k.draw(rm, 0f, 0f)
        // the fire: layered tongues of flame and rising embers
        k.saved {
            k.translate(0f, hearth); k.beginPath(); k.moveTo(130f, 2080f); k.lineTo(130f, 1700f); k.quadTo(290f, 1600f, 450f, 1700f); k.lineTo(450f, 2080f); k.clip()
            k.op = Op.LIGHTER
            for (i in 0 until 16) {
                val x = 190f + i * 14f
                val h = 120f + 80f * abs(sinf(t * 2.3f + i * 1.7f)) + 40f * sinf(t * 5.1f + i)
                val w = 30f + 10f * sinf(t * 3f + i)
                k.fs(k.lin(0f, 1960f - h, 0f, 1960f, 0f to rgba(255, 120, 30, 0f), 0.5f to rgba(255, 140, 40, .35f), 1f to rgba(255, 220, 120, .6f)))
                k.beginPath(); k.moveTo(x - w, 1960f); k.quadTo(x - w * 0.6f + sinf(t * 4f + i) * 10f, 1960f - h * 0.6f, x + sinf(t * 3f + i) * 14f, 1960f - h); k.quadTo(x + w * 0.6f, 1960f - h * 0.6f, x + w, 1960f); k.fill()
            }
            for (i in 0 until 18) { val p = fmod(t * 0.4f + i / 18f, 1f); k.fs(rgba(255, 170, 80, 1f - p)); k.dot(220f + (i * 37) % 160 + sinf(t + i) * 20f, 1950f - p * 300f, 2.5f) }
        }
        // the fire lights the room, and pipe smoke curls up from the mantel
        val fl = 0.85f + 0.15f * sinf(t * 6.3f) * sinf(t * 2.9f)
        k.saved { k.op = Op.LIGHTER; glow(k, 290f, 1830f, 900f * fl, rgb(255, 150, 70), 0.24f); glow(k, 290f, 2030f, 400f * fl, rgb(255, 160, 80), 0.16f) }
        for (i in 0 until 10) {
            val p = fmod(t * 0.12f + i / 10f, 1f)
            val x = 200f + sinf(p * 6f + t * 0.5f) * 40f * p
            val y = 1380f - p * 260f
            k.fs(rgba(200, 200, 190, 0.05f * sinf(PIF * p))); ell(k, x, y, 14f + p * 50f, 10f + p * 24f, p * 2f)
        }
        // the oil lamp's glow, and bubbles rising in the green flask
        k.saved { k.op = Op.LIGHTER; glow(k, 650f, 1080f, 300f, rgb(255, 200, 120), 0.3f + 0.03f * sinf(t * 5.3f)); glow(k, 650f, 1075f, 60f, rgb(255, 230, 170), 0.6f) }
        for (i in 0 until 7) { val p = fmod(t * 0.6f + i / 7f, 1f); k.fs(rgba(220, 255, 230, 0.8f * (1f - p))); k.dot(910f + sinf(i * 2.3f + t * 3f) * 8f, 1162f - p * 60f, 3f + i % 3) }
        for (i in 0 until 4) { val p = fmod(t * 0.2f + i / 4f, 1f); k.fs(rgba(220, 240, 230, 0.12f * sinf(PIF * p))); k.oval(1012f + sinf(t + i) * 10f, 1150f - p * 140f, 10f + p * 30f, 8f + p * 14f) }
        vignette(k, 0.6f)
    }

    /** Now and then a hansom cab clatters past in the fog, its lamp swinging. */
    private fun cab(k: Sk, t: Float) {
        val q = fmod(t, 26f)
        if (q >= 9f) return
        val x = lerp(wx1 + 260f, wx0 - 360f, q / 9f)
        val y = 1050f
        val bob = sinf(q * 9f) * 3f
        k.fs(rgba(14, 18, 20, .85f)); k.ss(rgba(14, 18, 20, .85f))
        k.saved {
            k.cap = Paint.Cap.ROUND
            k.translate(x, y)
            val lg = sinf(q * 9f)
            k.lw = 9f; for ((lx, sd) in listOf(-20f to 1f, 10f to -1f, 50f to 1f, 74f to -1f)) k.line(lx, -90f, lx + lg * sd * 14f, -10f)
            k.oval(26f, -112f + bob, 66f, 32f); k.beginPath(); k.moveTo(-20f, -130f + bob); k.lineTo(-56f, -190f + bob); k.lineTo(-80f, -176f + bob); k.lineTo(-40f, -110f + bob); k.fill()
            k.lw = 6f; k.beginPath(); k.moveTo(92f, -120f); k.quadTo(110f, -110f, 104f, -80f); k.stroke()
            // the cab behind the horse
            k.translate(150f, 0f); k.beginPath(); k.arc(70f, -60f, 60f, 0f, 7f); k.lw = 6f; k.stroke()
            k.lw = 2f; for (i in 0 until 6) { val a = i / 6f * 3.14f + q * 4f; k.line(70f + cosf(a) * 58f, -60f + sinf(a) * 58f, 70f - cosf(a) * 58f, -60f - sinf(a) * 58f) }
            k.beginPath(); k.moveTo(10f, -80f + bob); k.lineTo(130f, -80f + bob); k.lineTo(140f, -230f + bob); k.lineTo(20f, -240f + bob); k.closePath(); k.fill(); k.fillRect(100f, -280f + bob, 70f, 20f); k.dot(140f, -300f + bob, 16f); k.fillRect(128f, -336f + bob, 24f, 26f)
            k.lw = 4f; k.line(10f, -100f + bob, -90f, -120f + bob)
        }
        k.saved { k.op = Op.LIGHTER; glow(k, x + 160f, y - 200f + bob, 60f, rgb(255, 200, 120), 0.6f) }
    }
}
