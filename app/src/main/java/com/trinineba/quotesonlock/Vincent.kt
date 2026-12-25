package com.trinineba.quotesonlock

import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.max

/**
 * A cartoon Vincent van Gogh in flat shapes, the same style as Evey by the lake. He is drawn standing on y = 0 and
 * about 300 units tall, facing us, with his hat's crown near y = -300. [VincentVisits] says when and where he turns up.
 */
internal object Vincent {
    enum class Legs { NONE, STAND, WALK }

    /** A hand: where it is, and what it holds, drawn at the hand's place. */
    class Hand(val x: Float, val y: Float, val holds: ((Sk, Float, Float) -> Unit)? = null)

    /** How he stands and what his face does in one frame. */
    class Pose(
        /** Seconds, for the small movements that never stop (beard, candle flames). */
        val t: Float,
        /** The turn of his head, -1 (our left) to 1 (our right). */
        val look: Float = 0f,
        /** Where his eyes point, up (-1) to down (1). */
        val gaze: Float = 0f,
        val tilt: Float = 0f,
        val blink: Float = 0f,
        /** Closed eyes curve upwards, as in a laugh. */
        val merry: Boolean = false,
        val smile: Float = 0.6f,
        val open: Float = 0f,
        val brow: Float = 0f,
        val hatOn: Boolean = true,
        /** A sunflower in the hat band. */
        val flower: Boolean = false,
        /** Candles round the brim, as the story goes he wore to paint at night. */
        val candles: Boolean = false,
        val legs: Legs = Legs.STAND,
        /** The step, in radians: a full turn is two steps. */
        val step: Float = 0f,
        val right: Hand,
        val left: Hand,
        /** The left arm crosses in front of him. */
        val leftFront: Boolean = false,
        /** The right arm passes in front of his face. */
        val rightOver: Boolean = false,
        /** Straps over the shoulders, for what he carries in [back]. */
        val straps: Boolean = false,
        val back: ((Sk) -> Unit)? = null,
    )

    private const val SKIN = 0xEBB98F
    private const val SKIN_SHADE = 0xD69B72
    private const val HAIR = 0xD9722E
    private const val HAIR_SHADE = 0xB4541F
    private const val HAIR_LIGHT = 0xF09A4A
    private const val SMOCK = 0x3F78A8
    private const val SMOCK_SHADE = 0x2C5A85
    private const val SMOCK_LIGHT = 0x6FA3C8
    private const val LINEN = 0xF1E7D2
    private const val TROUSERS = 0x6B5138
    private const val TROUSERS_SHADE = 0x523C29
    private const val BOOT = 0x33261D
    private const val SOLE = 0x1F1611
    private const val STRAW = 0xEDC65C
    private const val STRAW_SHADE = 0xCF9F3A
    private const val STRAW_LIGHT = 0xF8DF8E
    private const val BAND = 0x2F5E86
    private const val INK = 0x2E211A
    private const val WOOD = 0xA8713C
    private const val WOOD_SHADE = 0x84552A
    private const val CANVAS = 0xF6EEDC
    private const val CANVAS_EDGE = 0xC9BB9B
    private const val EYE = 0x3E8F86

    private val SIDES = floatArrayOf(-1f, 1f)
    private const val HEAD_Y = -222f

    private inline fun Sk.shape(color: Int, a: Float = 1f, path: SPath.() -> Unit) {
        beginPath()
        this.path.path()
        fs(hexa(color, a))
        fill()
    }

    private inline fun Sk.stroked(color: Int, width: Float, path: SPath.() -> Unit) {
        beginPath()
        this.path.path()
        ss(hex(color)); lw = width; cap = Paint.Cap.ROUND; join = Paint.Join.ROUND
        stroke()
    }

    /** Short curved brush dabs, five numbers each: from x, y to x, y, and how far the middle bows sideways. */
    private fun Sk.dabs(color: Int, width: Float, vararg d: Float) = stroked(color, width) {
        for (i in d.indices step 5) {
            moveTo(d[i], d[i + 1])
            quadTo((d[i] + d[i + 2]) / 2f + d[i + 4], (d[i + 1] + d[i + 3]) / 2f, d[i + 2], d[i + 3])
        }
    }

    // ---- the whole figure ----------------------------------------------------------------------------

    fun draw(k: Sk, o: Pose) {
        val walking = o.legs == Legs.WALK
        if (o.legs != Legs.NONE) {
            val bob = lift(o)
            leg(k, 1f, o, bob, walking)
            leg(k, -1f, o, bob, walking)
        }
        k.saved {
            k.translate(0f, lift(o))
            o.back?.invoke(k)
            if (!o.leftFront) arm(k, 1f, o.left, front = false)
            smock(k, o)
            if (o.leftFront) arm(k, 1f, o.left, front = true)
            if (!o.rightOver) arm(k, -1f, o.right, front = true)
            head(k, o)
            if (o.rightOver) arm(k, -1f, o.right, front = true)
        }
    }

    /** The candle flames alone, in place on his hat: drawn last, so nothing that shades him dims them. */
    fun flames(k: Sk, o: Pose) = k.saved {
        toHead(k, o)
        toHat(k, o)
        for (i in WICKS.indices step 3) {
            val x = WICKS[i]
            val y = WICKS[i + 1]
            val s = WICKS[i + 2]
            val f = 1f + 0.13f * sinf(o.t * 11f + s * 3f) + 0.07f * sinf(o.t * 17f + s)
            val lean = 1.6f * sinf(o.t * 3.1f + s)
            k.fs(k.rad(x, y - 24f, 0f, 26f, 0f to hexa(0xFFC85A, 0.6f), 1f to hexa(0xFFB446, 0f)))
            k.dot(x, y - 24f, 26f)
            k.shape(0xFBAF35) {
                moveTo(x - 4.5f, y - 20f); quadTo(x - 4.5f, y - 28f, x + lean, y - 20f - 19f * f)
                quadTo(x + 5f, y - 27f, x + 4.5f, y - 20f); quadTo(x, y - 14f, x - 4.5f, y - 20f)
            }
            k.fs(hex(0xFFF6CC))
            k.oval(x + lean * 0.3f, y - 22.5f, 2.3f, 5f * f)
        }
    }

    /** The little rise of each step. */
    private fun lift(o: Pose) = if (o.legs == Legs.WALK) -3f * abs(sinf(o.step)) else 0f

    private fun leg(k: Sk, side: Float, o: Pose, bob: Float, walking: Boolean) {
        val color = if (side > 0f) TROUSERS_SHADE else TROUSERS
        val hipX: Float
        val x: Float
        val y: Float
        var turn = 0f
        if (walking) {
            val p = o.step + if (side > 0f) PIF else 0f
            val swing = sinf(p)
            val forward = cosf(p)
            hipX = side * 5f
            x = 34f * swing + 4f
            y = -9f - 15f * max(0f, forward)
            turn = 0.32f * swing * (if (forward > 0f) -1f else -0.5f)
        } else {
            hipX = side * 13f
            x = side * 17f
            y = -9f
        }
        val e = reach(hipX, -92f + bob, x, y, 43f, 43f, if (walking) -1f else side * 0.01f)
        // The shin stops inside the boot.
        k.stroked(color, 26f) { moveTo(hipX, -92f + bob); lineTo(e[2], e[3]) }
        k.stroked(color, 25f) { moveTo(e[2], e[3]); lineTo(lerp(e[2], e[0], 0.78f), lerp(e[3], e[1], 0.78f)) }
        k.saved {
            k.translate(e[0] + if (walking) 4f else side * 4f, e[1])
            k.rotate(turn)
            k.scale(if (walking) 1f else side, 1f)
            k.shape(BOOT) { moveTo(-13f, -8f); lineTo(9f, -8f); quadTo(24f, -4f, 24f, 9f); lineTo(-13f, 9f); close() }
            k.shape(SOLE) { rect(-13f, 6f, 37f, 4f) }
        }
    }

    /**
     * A two-part limb of lengths [l1] and [l2] from ([x0], [y0]) towards ([tx], [ty]), its joint to one side or the
     * other by the sign of [bend]: the end's x, y, then the joint's.
     */
    private fun reach(x0: Float, y0: Float, tx: Float, ty: Float, l1: Float, l2: Float, bend: Float): FloatArray {
        var dx = tx - x0
        var dy = ty - y0
        var d = max(0.01f, hypot(dx, dy))
        val far = (l1 + l2) * 0.999f
        if (d > far) { dx *= far / d; dy *= far / d; d = far }
        val a = atan2(dy, dx) + acos(((l1 * l1 + d * d - l2 * l2) / (2f * l1 * d)).coerceIn(-1f, 1f)) * bend
        return floatArrayOf(x0 + dx, y0 + dy, x0 + l1 * cosf(a), y0 + l1 * sinf(a))
    }

    private fun arm(k: Sk, side: Float, hand: Hand, front: Boolean) {
        val sx = side * 33f
        val sy = -158f
        val color = if (front) SMOCK else SMOCK_SHADE
        val e = reach(sx, sy, hand.x, hand.y, 44f, 42f, side)
        k.stroked(color, 25f) { moveTo(sx, sy); lineTo(e[2], e[3]) }
        k.stroked(color, 21f) { moveTo(e[2], e[3]); lineTo(e[0], e[1]) }
        val a = atan2(e[1] - e[3], e[0] - e[2])
        val c = cosf(a)
        val s = sinf(a)
        k.stroked(LINEN, 19f) { moveTo(e[0] - 2f * c, e[1] - 2f * s); lineTo(e[0] + c, e[1] + s) }
        if (front) k.dabs(
            SMOCK_LIGHT, 2.2f,
            sx - 4f, sy + 4f, (sx + e[2]) / 2f - 4f, (sy + e[3]) / 2f, 0f,
            e[2] - 3f, e[3] + 2f, (e[2] + e[0]) / 2f - 3f, (e[3] + e[1]) / 2f, 0f,
        )
        val hx = e[0] + 9f * c
        val hy = e[1] + 9f * s
        k.fs(hex(SKIN))
        k.dot(hx, hy, 9f)
        hand.holds?.invoke(k, hx, hy)
    }

    private fun SPath.smockShape() {
        moveTo(-24f, -178f); quadTo(-46f, -172f, -45f, -146f); bezTo(-43f, -120f, -46f, -100f, -49f, -78f)
        quadTo(0f, -66f, 49f, -78f); bezTo(46f, -100f, 43f, -120f, 45f, -146f); quadTo(46f, -172f, 24f, -178f); close()
    }

    private fun smock(k: Sk, o: Pose) {
        k.shape(SMOCK) { smockShape() }
        k.saved {
            k.beginPath(); k.path.smockShape(); k.clip()
            k.shape(SMOCK_SHADE) { moveTo(20f, -190f); quadTo(26f, -120f, 16f, -60f); lineTo(70f, -60f); lineTo(70f, -190f) }
        }
        k.dabs(
            SMOCK_LIGHT, 2.4f,
            -35f, -150f, -36f, -134f, -2f, -28f, -128f, -29f, -110f, -2f, -37f, -106f, -39f, -90f, -2f,
            -17f, -140f, -17f, -124f, -2f, -20f, -98f, -21f, -84f, -2f,
        )
        k.dabs(SMOCK, 2.4f, 31f, -150f, 31f, -134f, 2f, 26f, -124f, 25f, -108f, 2f, 36f, -104f, 38f, -90f, 2f)
        val f = o.look * 5f
        k.stroked(SMOCK_SHADE, 2.4f) { moveTo(f, -160f); quadTo(f * 1.2f, -120f, f * 0.6f, -74f) }
        k.fs(hex(LINEN))
        for (y in BUTTONS) k.dot(f + 5f, y, 2.8f)
        k.shape(LINEN) {
            moveTo(-23f, -181f); lineTo(-27f, -164f); lineTo(-4f + o.look * 4f, -158f); lineTo(f, -168f)
            lineTo(6f + f, -158f); lineTo(27f, -164f); lineTo(23f, -181f)
        }
        if (o.straps) for (s in SIDES) k.stroked(WOOD_SHADE, 5f) { moveTo(s * 27f, -176f); quadTo(s * 31f, -145f, s * 36f, -122f) }
    }

    // ---- the head ------------------------------------------------------------------------------------

    private fun toHead(k: Sk, o: Pose) {
        k.translate(0f, HEAD_Y)
        k.rotate(o.tilt)
    }

    private fun toHat(k: Sk, o: Pose) {
        k.translate(-o.look * 1.35f, -39f)
        k.rotate(-0.05f)
    }

    private fun SPath.faceShape() {
        moveTo(-34f, -34f); bezTo(-37f, -10f, -37f, 6f, -29f, 20f); quadTo(-18f, 40f, 0f, 42f)
        quadTo(18f, 40f, 29f, 20f); bezTo(37f, 6f, 37f, -10f, 34f, -34f); close()
    }

    /** The beard: a ragged wedge from ear to ear, its tips stirring a little. [f] is how far the face has turned. */
    private fun SPath.beardShape(f: Float, stir: Float) {
        for (i in BEARD.indices step 2) {
            val x = BEARD[i] + f * 0.25f
            val y = BEARD[i + 1] + if (BEARD[i + 1] > 52f) stir else 0f
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        bezTo(33f, 8f, 29f + f * 0.5f, 13f, 17f + f, 13f)
        quadTo(f, 9f, -17f + f, 13f)
        bezTo(-29f + f * 0.5f, 13f, -33f, 8f, -37f + f * 0.25f, -8f)
    }

    private fun head(k: Sk, o: Pose) = k.saved {
        toHead(k, o)
        // The features slide sideways as he turns; the nose, being nearest, slides furthest.
        val f = o.look * 9f
        val n = o.look * 7f
        k.shape(HAIR_SHADE) {
            moveTo(-37f, -28f); lineTo(-45f, -12f); lineTo(-39f, -10f); lineTo(-44f, 4f); lineTo(-32f, 8f)
            lineTo(32f, 8f); lineTo(44f, 4f); lineTo(39f, -10f); lineTo(45f, -12f); lineTo(37f, -28f)
        }
        for (s in SIDES) {
            val x = s * 37f - f * 0.45f
            k.shape(if (s < 0f) SKIN else SKIN_SHADE) { blob(x, -2f, 7.5f, 11f, s * 0.15f) }
            k.shape(if (s < 0f) SKIN_SHADE else 0xBF825C) { blob(x + s, -2f, 3.5f, 6.2f, s * 0.15f) }
        }
        k.shape(SKIN) { faceShape() }
        k.saved {
            k.beginPath(); k.path.faceShape(); k.clip()
            k.shape(SKIN_SHADE) {
                moveTo(17f + f, -40f); quadTo(25f + f, -8f, 17f + f, 14f); lineTo(22f, 50f); lineTo(60f, 50f); lineTo(60f, -40f)
            }
            // the shadow of the brim
            if (o.hatOn) k.shape(0x783C1E, 0.28f) { rect(-50f, -50f, 100f, 17f); blob(0f, -33f, 40f, 6f) }
        }
        beard(k, o, f)
        mouth(k, o, f)
        for (s in SIDES) eye(k, o, s, s * 14.5f + f)
        k.shape(SKIN_SHADE) {
            moveTo(-3f + f, -10f); lineTo(4f + f + n * 0.3f, -10f); quadTo(7f + f + n * 0.5f, 2f, 9f + f + n * 0.5f, 9f)
            quadTo(2f + f + n * 0.5f, 16f, -6f + f + n * 0.4f, 11f)
        }
        k.shape(SKIN) {
            moveTo(-3.5f + f, -12f); lineTo(2f + f + n * 0.3f, -11f); quadTo(4f + f + n * 0.5f, 1f, 4.5f + f + n * 0.5f, 10f)
            quadTo(-2f + f + n * 0.5f, 14f, -7f + f + n * 0.4f, 9f); quadTo(-4f + f, 2f, -3.5f + f, -12f)
        }
        if (o.smile > 0.5f) for (s in SIDES) k.shape(0xE26E50, 0.3f) { blob(s * 23f + f, 4f, 6f, 4f) }
        if (o.hatOn) k.saved { toHat(k, o); hat(k, o.flower, o.candles) } else bareHead(k, f)
    }

    private fun beard(k: Sk, o: Pose, f: Float) {
        val stir = sinf(o.t * 2.1f) * 0.6f
        k.shape(HAIR) { beardShape(f, stir) }
        k.saved {
            k.beginPath(); k.path.beardShape(f, stir); k.clip()
            k.shape(HAIR_SHADE) { moveTo(24f + f, -10f); quadTo(20f + f, 30f, 8f, 60f); lineTo(60f, 60f); lineTo(60f, -10f) }
        }
        k.dabs(
            HAIR_LIGHT, 2.2f,
            -33f, 8f, -31f, 17f, -2f, -27f, 20f, -24f, 30f, -2f, -17f, 31f, -14f, 39f, -1f, -6f, 36f, -5f, 45f, 0f, -20f, 17f, -18f, 25f, -2f,
        )
        k.dabs(HAIR_LIGHT, 1.8f, 8f, 35f, 8f, 43f, 1f, 17f, 29f, 16f, 37f, 1f)
        k.dabs(HAIR, 2f, 27f, 12f, 26f, 21f, 1f, 24f, 28f, 21f, 35f, 1f)
    }

    private fun mouth(k: Sk, o: Pose, f: Float) = k.saved {
        k.translate(f, 0f)
        val sm = o.smile
        if (o.open > 0.05f) {
            val d = 24f + 13f * o.open
            k.shape(0x6E2A22) { moveTo(-10f, 22f); quadTo(0f, 24f, 10f, 22f); quadTo(7f, d, 0f, d); quadTo(-7f, d, -10f, 22f) }
            k.fs(hex(0xD9776A))
            k.oval(0f, 23f + 10f * o.open, 4.6f, 2.6f * o.open)
        } else {
            k.stroked(0x7A2F1C, 2.6f) { moveTo(-10f, 24f - sm * 2f); quadTo(0f, 24f + sm * 7f, 10f, 24f - sm * 2f) }
        }
        // the moustache, its tips lifting with the smile
        val tip = 24f - sm * 5f
        k.dabs(HAIR_SHADE, 3f, -23f, tip + 2f, -3f, 23f, 1f, 3f, 23f, 23f, tip + 2f, -1f)
        k.shape(HAIR_LIGHT) {
            moveTo(0f, 11f); quadTo(-13f, 10f, -23f, tip); quadTo(-12f, 22f, -1f, 21f); lineTo(1f, 21f)
            quadTo(12f, 22f, 23f, tip); quadTo(13f, 10f, 0f, 11f)
        }
        k.shape(HAIR) { moveTo(1f, 11f); lineTo(1f, 21f); quadTo(12f, 22f, 23f, tip); quadTo(13f, 10f, 1f, 11f) }
        k.dabs(HAIR, 1.8f, -5f, 14f, -14f, 18f, -1f)
        k.dabs(HAIR_LIGHT, 1.8f, 4f, 15f, 12f, 18f, 1f)
    }

    private fun eye(k: Sk, o: Pose, s: Float, x: Float) {
        val y = -9f
        val open = 1f - o.blink
        if (open < 0.25f) {
            k.stroked(INK, 2.4f) { moveTo(x - 6.5f, y + 1f); quadTo(x, y + if (o.merry) -5f else 4.5f, x + 6.5f, y + 1f) }
        } else {
            k.fs(hex(0xFBF6EA))
            k.oval(x, y, 7.2f, 6.6f * open)
            k.saved {
                k.beginPath(); k.path.blob(x, y, 7.2f, 6.6f * open); k.clip()
                val px = x + o.look * 2.6f
                val py = y + o.gaze * 2.6f
                k.fs(hex(EYE)); k.dot(px, py, 4.8f)
                k.fs(hex(INK)); k.dot(px, py, 2.7f)
                k.fs(hex(0xFFFFFF)); k.dot(px - 1.5f, py - 1.8f, 1.4f)
            }
            k.stroked(INK, 2.2f) { moveTo(x - 7.4f, y - 1.5f * open); quadTo(x, y - 8.6f * open, x + 7.4f, y - 1.5f * open) }
        }
        val b = -20f - o.brow * 4f
        k.shape(if (s < 0f) HAIR else HAIR_SHADE) {
            moveTo(x - s * 9f, b - 1f); quadTo(x + s * 2f, b - 6f, x + s * 11f, b + 3f); quadTo(x + s * 2f, b, x - s * 8f, b + 4f)
        }
    }

    /** Swept-back hair, for when the hat is in his hand. */
    private fun bareHead(k: Sk, f: Float) {
        k.shape(HAIR) {
            for (i in HAIRLINE.indices step 2) if (i == 0) moveTo(HAIRLINE[i], HAIRLINE[i + 1]) else lineTo(HAIRLINE[i], HAIRLINE[i + 1])
            quadTo(28f, -34f, 14f + f, -35f); quadTo(-4f + f, -31f, -18f + f, -37f); quadTo(-30f, -33f, -36f, -20f)
        }
        k.dabs(HAIR_LIGHT, 2.2f, -29f, -38f, -24f, -47f, -1f, -16f, -41f, -11f, -49f, -1f, -2f, -39f, 0f, -52f, -1f)
        k.dabs(HAIR_SHADE, 2.2f, 12f, -39f, 15f, -49f, 1f, 24f, -37f, 27f, -43f, 1f, -8f, -38f, -6f, -46f, 0f)
    }

    // ---- his things ----------------------------------------------------------------------------------

    /** The straw hat, the middle of its brim at 0, 0. */
    fun hat(k: Sk, flower: Boolean, candles: Boolean = false) {
        k.fs(hex(STRAW_SHADE)); k.oval(0f, 1f, 60f, 15f)
        k.fs(hex(STRAW)); k.oval(0f, -2f, 60f, 14f)
        k.shape(STRAW) {
            moveTo(-33f, -4f); bezTo(-34f, -30f, -27f, -45f, -12f, -44f); quadTo(0f, -39f, 12f, -44f)
            bezTo(27f, -45f, 34f, -30f, 33f, -4f); quadTo(0f, 6f, -33f, -4f)
        }
        k.shape(STRAW_SHADE) {
            moveTo(33f, -4f); bezTo(34f, -30f, 27f, -45f, 12f, -44f); bezTo(20f, -34f, 20f, -18f, 17f, 0f); quadTo(26f, -1f, 33f, -4f)
        }
        k.shape(BAND) { moveTo(-33.5f, -13f); quadTo(0f, -2f, 33.5f, -13f); lineTo(33f, -3f); quadTo(0f, 8f, -33f, -3f) }
        k.dabs(
            STRAW_LIGHT, 2f,
            -52f, -3f, -40f, 1f, 0f, -24f, -34f, -20f, -22f, 0f, -12f, -38f, -11f, -24f, 0f, 2f, -36f, 3f, -22f, 0f,
            -46f, -7f, -38f, -8f, 0f, 38f, 3f, 48f, -1f, 0f, -10f, 7.5f, 6f, 8f, 0f,
        )
        k.dabs(STRAW_SHADE, 1.8f, -29f, -26f, -27f, -17f, 0f, -17f, -30f, -15f, -18f, 0f, 8f, -37f, 9f, -24f, 0f)
        if (flower) sunflower(k, -25f, -14f, 13f)
        if (candles) for (i in WICKS.indices step 3) {
            val x = WICKS[i]
            val y = WICKS[i + 1]
            k.shape(0xF4EAD0) { roundRect(x - 4f, y - 17f, 8f, 18f, 2f) }
            k.shape(0xD9C8A0) { rect(x + 1.5f, y - 16f, 2.5f, 17f) }
        }
    }

    private fun sunflower(k: Sk, x: Float, y: Float, r: Float) = k.saved {
        k.translate(x, y)
        for (row in 0..1) {
            k.fs(hex(if (row == 0) 0xE5A61F else 0xFBD13B))
            for (i in 0 until 11) k.saved { k.rotate((i + row * 0.5f) * TAU / 11f); k.oval(r * 0.68f, 0f, r * 0.42f, r * 0.19f) }
        }
        k.fs(hex(0x5A3518)); k.dot(0f, 0f, r * 0.44f)
        k.fs(hex(0x7E4E22)); k.dot(-r * 0.06f, -r * 0.06f, r * 0.25f)
    }

    /** A paintbrush held at ([x], [y]), pointing along [a] radians, its tip loaded with [paint]. */
    fun brush(k: Sk, x: Float, y: Float, a: Float, paint: Int) = k.saved {
        k.translate(x, y)
        k.rotate(a)
        k.stroked(WOOD_SHADE, 3.4f) { moveTo(-16f, 0f); lineTo(24f, 0f) }
        k.stroked(0xC9C9C4, 4.6f) { moveTo(24f, 0f); lineTo(30f, 0f) }
        k.shape(paint) { moveTo(31f, -3.6f); quadTo(40f, -3f, 44f, 0f); quadTo(40f, 3f, 31f, 3.6f) }
    }

    fun palette(k: Sk, x: Float, y: Float) = k.saved {
        k.translate(x, y)
        k.rotate(-0.18f)
        k.fs(hex(WOOD_SHADE)); k.oval(0f, 2f, 31f, 16f)
        k.fs(hex(0xC98F52)); k.oval(0f, 0f, 31f, 15f)
        for (i in PAINTS.indices) k.shape(PAINTS[i]) { blob(PAINT_AT[i * 2], PAINT_AT[i * 2 + 1], 5f, 3.4f, 0.2f) }
        k.fs(hex(WOOD_SHADE)); k.oval(-12f, 6f, 4f, 2.6f)
    }

    /** His easel at ([x], [y]), the wheat field on it painted as far as [done] (0 to 1). */
    fun easel(k: Sk, x: Float, y: Float, done: Float) = k.saved {
        k.translate(x, y)
        k.stroked(WOOD_SHADE, 6f) { moveTo(4f, -165f); lineTo(30f, 0f) }
        k.stroked(WOOD, 7f) { moveTo(0f, -178f); lineTo(-34f, 0f); moveTo(6f, -178f); lineTo(52f, 0f) }
        k.saved {
            k.cv.skew(0f, -0.07f)
            k.shape(CANVAS_EDGE) { rect(-41f, -158f, 98f, 76f) }
            k.shape(CANVAS) { rect(-44f, -160f, 97f, 76f) }
            k.beginPath(); k.path.rect(-40f, -156f, 89f, 68f); k.clip()
            var i = 0
            for (g in FIELD) {
                for (l in g.lines.indices step 4) {
                    val p = (done * FIELD_STROKES - i++).coerceIn(0f, 1f)
                    val a = g.lines
                    if (p > 0f) k.stroked(g.color, g.width) { moveTo(a[l], a[l + 1]); lineTo(lerp(a[l], a[l + 2], p), lerp(a[l + 1], a[l + 3], p)) }
                }
            }
        }
        k.stroked(WOOD, 7f) { moveTo(-48f, -78f); lineTo(60f, -86f) }
    }

    /** A finished lavender field and the sticks of a folded easel, carried on his back and swaying with [sway]. */
    fun pack(k: Sk, sway: Float) = k.saved {
        k.translate(-24f, -128f)
        k.rotate(-0.2f + 0.02f * sway)
        k.stroked(WOOD_SHADE, 6f) { moveTo(-30f, 56f); lineTo(18f, -92f); moveTo(-6f, 60f); lineTo(34f, -88f) }
        k.shape(CANVAS_EDGE) { rect(-56f, -52f, 96f, 84f) }
        k.shape(CANVAS) { rect(-60f, -55f, 96f, 84f) }
        k.beginPath(); k.path.rect(-56f, -51f, 88f, 76f); k.clip()
        for (i in ROWS.indices) {
            val y = -45f + i * 9.3f
            k.stroked(ROWS[i], 10f) { moveTo(-62f, y); lineTo(38f, y - 1f) }
        }
        k.fs(hex(0xFFE08A)); k.dot(-36f, -37f, 7f)
    }

    private class Strokes(val color: Int, val width: Float, vararg val lines: Float)

    /** The wheat field with its cypress, in the order he paints it. */
    private val FIELD = listOf(
        Strokes(0x6FA6D6, 8f, -40f, -150f, 50f, -152f, -40f, -141f, 50f, -143f, -40f, -133f, 50f, -134f),
        Strokes(0xF2F0E2, 5f, -20f, -146f, 4f, -147f, -28f, -138f, -8f, -139f, 14f, -140f, 34f, -142f),
        Strokes(0x3E6E4E, 8f, -40f, -122f, 50f, -124f),
        Strokes(0xE9B93A, 7f, -40f, -113f, 50f, -114f, -40f, -105f, 50f, -107f, -40f, -97f, 50f, -99f, -40f, -90f, 50f, -91f),
        Strokes(0x1F4A35, 9f, 30f, -116f, 33f, -150f, 37f, -114f, 38f, -136f),
        Strokes(0xC98A1F, 2.5f, -30f, -108f, -14f, -110f, -4f, -101f, 14f, -103f, -34f, -95f, -18f, -96f, 18f, -93f, 36f, -95f),
    )
    private val FIELD_STROKES = FIELD.sumOf { it.lines.size / 4 }

    private val ROWS = intArrayOf(0xE8A98C, 0xC6B4D8, 0x8E7BB8, 0x6B4F9E, 0x57408C, 0x7A5FB0, 0x4C6B3A, 0x5B4390)
    private val PAINTS = intArrayOf(0xF4C430, 0xE2662B, 0xF7F2E4, 0x3C7FC0, 0x3B8C5A, 0x2A3F7D)
    private val PAINT_AT = floatArrayOf(-18f, -3f, -8f, -8f, 4f, -9f, 15f, -6f, 21f, 1f, 12f, 6f)
    private val BUTTONS = floatArrayOf(-142f, -118f, -94f)

    /** The candles on the brim: x, y and each flame's own rhythm. */
    private val WICKS = floatArrayOf(-44f, -6f, 0f, -17f, 1f, 1.7f, 17f, 1f, 3.1f, 44f, -6f, 4.4f)

    private val BEARD = floatArrayOf(
        -37f, -8f, -41f, 4f, -36f, 6f, -40f, 18f, -33f, 19f, -34f, 32f, -25f, 32f, -23f, 44f, -14f, 42f, -9f, 53f, -2f, 47f,
        4f, 55f, 9f, 46f, 17f, 49f, 19f, 39f, 28f, 38f, 27f, 27f, 36f, 24f, 34f, 12f, 41f, 8f, 37f, -8f,
    )
    private val HAIRLINE = floatArrayOf(
        -36f, -20f, -42f, -32f, -36f, -34f, -38f, -47f, -27f, -46f, -23f, -57f, -11f, -52f, -2f, -61f, 8f, -53f, 20f, -58f,
        24f, -47f, 37f, -46f, 35f, -34f, 42f, -30f, 36f, -20f,
    )
}
