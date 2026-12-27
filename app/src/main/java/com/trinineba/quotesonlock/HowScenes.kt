package com.trinineba.quotesonlock

import java.util.Locale
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The hand-drawn motion pictures for How things work, one per thing, on a 332 x 250 canvas (see HowMotion).
 * Each draws itself in over about 1.6 seconds, then loops, and returns which of the diagram's steps it is
 * showing (-1 while it draws in). The part doing the work at each step turns the accent colour.
 */
internal const val PF = PI.toFloat()

object HowScenes {
    /** The scenes that tell a myth or folktale rather than show how a thing works. */
    val tales = setOf("Papa Bois", "La Diablesse", "The Soucouyant", "How Anansi Got the Stories", "Persephone and the Seasons",
        "The Douens", "The Lagahoo", "Mama Dlo", "The Moko Jumbie", "The Rolling Calf", "The Moongazer", "Gang Gang Sara", "Baba Yaga", "Sisyphus")

    val all: Map<String, HowScene> by lazy {
        mapOf(
            "The Loudspeaker" to loudspeaker,
            "Echoes" to echoes,
            "The Lightning Rod" to lightningRod,
            "The Steelpan" to HowSound.steelpan,
            "Guitar Strings" to HowSound.guitar,
            "The Piano" to HowSound.piano,
            "The Microphone" to HowSound.microphone,
            "Why Your Recorded Voice Sounds Strange" to HowSound.recordedVoice,
            "The Microwave Oven" to HowKitchen.microwave,
            "The Refrigerator" to HowKitchen.fridge,
            "Popcorn" to HowKitchen.popcorn,
            "The Electric Kettle" to HowKitchen.kettle,
            "The Toaster" to HowKitchen.toaster,
            "The Pin Tumbler Lock" to HowHome.lock,
            "The Mechanical Clock" to HowHome.clock,
            "Circuit Breakers" to HowHome.breaker,
            "The Zip" to HowHome.zip,
            "The Smoke Alarm" to HowHome.smokeAlarm,
            "The Flushing Toilet" to HowHome.toilet,
            "The Phases of the Moon" to HowWorld.moonPhases,
            "Thunder and Lightning" to HowWorld.thunder,
            "The Heart" to HowWorld.heart,
            "Hydroelectric Power" to HowWorld.hydro,
            "Wind Turbines" to HowWorld.windTurbine,
            "The Electric Motor" to HowMove.electricMotor,
            "Why Ships Float" to HowMove.ships,
            "The Rocket" to HowMove.rocket,
            "Traffic Lights" to HowMove.trafficLights,
            "The Compass" to HowMove.compass,
            "The Car Engine" to HowMove.carEngine,
            "Hydraulic Brakes" to HowMove.hydraulicBrakes,
            "Airbags" to HowMove.airbags,
            "The Touchscreen" to HowMove.touchscreen,
            "Fibre-Optic Cables" to HowMove.fibre,
            "Submarines" to HowMove.submarine,
            "Vaccines" to HowNature.vaccines,
            "How Muscles Pull" to HowNature.muscles,
            "How Hearing Works" to HowNature.hearing,
            "Spectacles" to HowNature.spectacles,
            "How Clouds Form" to HowNature.clouds,
            "Wind" to HowNature.wind,
            "Hurricanes" to HowNature.hurricane,
            "Eclipses" to HowNature.eclipses,
            "Earthquakes" to HowNature.earthquakes,
            "Volcanoes" to HowNature.volcano,
            "Shooting Stars" to HowNature.shootingStars,
            "Goosebumps" to HowNature.goosebumps,
            "Solar Panels" to HowNature.solarPanels,
            "Bread Rising" to HowKitchen2.breadRising,
            "The Induction Hob" to HowKitchen2.inductionHob,
            "The Pressure Cooker" to HowKitchen2.pressureCooker,
            "Why Onions Make You Cry" to HowKitchen2.onions,
            "Why Food Browns" to HowKitchen2.foodBrowns,
            "The Espresso Machine" to HowKitchen2.espresso,
            "The Rice Cooker" to HowKitchen2.riceCooker,
            "Non-Stick Pans" to HowKitchen2.nonStick,
            "The Dishwasher" to HowKitchen2.dishwasher,
            "The Vacuum Flask" to HowKitchen2.vacuumFlask,
            "Making Ice Cream" to HowKitchen2.iceCream,
            "Air Conditioning" to HowCooling.airConditioning,
            "The Thermostat" to HowCooling.thermostat,
            "Heat Pumps" to HowCooling.heatPumps,
            "Inverter Air Conditioners" to HowCooling.inverter,
            "Humidity and Comfort" to HowCooling.humidity,
            "Evaporative Coolers" to HowCooling.evaporative,
            "The Dehumidifier" to HowCooling.dehumidifier,
            "Ceiling Fans" to HowCooling.ceilingFan,
            "Insulation" to HowCooling.insulation,
            "Refrigerants and the Ozone Layer" to HowCooling.refrigerants,
            "Car Air Conditioning" to HowCooling.carAircon,
            "GPS" to HowPocket.gps,
            "Wi-Fi" to HowPocket.wifi,
            "The Digital Camera" to HowPocket.camera,
            "Noise-Cancelling Headphones" to HowPocket.noiseCancelling,
            "The Lithium-Ion Battery" to HowPocket.battery,
            "Mobile Phone Calls" to HowPocket.mobileCalls,
            "Fingerprint Sensors" to HowPocket.fingerprint,
            "The Quartz Watch" to HowPocket.quartzWatch,
            "The Accelerometer" to HowPocket.accelerometer,
            "The Internet" to HowConnected.internet,
            "Bluetooth" to HowConnected.bluetooth,
            "QR Codes" to HowConnected.qrCode,
            "Barcodes" to HowConnected.barcode,
            "Contactless Payment" to HowConnected.contactless,
            "Atomic Clocks" to HowConnected.atomicClock,
            "Email" to HowConnected.email,
            "Encryption" to HowConnected.encryption,
            "Search Engines" to HowConnected.searchEngines,
            "How a Plane Flies" to HowTravel.plane,
            "Bicycle Balance" to HowTravel.bicycle,
            "The Lift" to HowTravel.lift,
            "The Helicopter" to HowTravel.helicopter,
            "The Hot-Air Balloon" to HowTravel.balloon,
            "Bridges" to HowTravel.bridges,
            "How Trains Stay on the Rails" to HowTravel.trains,
            "Sailing Against the Wind" to HowTravel.sailing,
            "Seatbelts" to HowTravel.seatbelts,
            "The Gearbox" to HowTravel.gearbox,
            "Anti-lock Brakes" to HowTravel.abs,
            "The Differential" to HowTravel.differential,
            "The Turbocharger" to HowTravel.turbo,
            "The Catalytic Converter" to HowTravel.catalytic,
            "Tyres and Grip" to HowTravel.tyres,
            "The Electric Car" to HowTravel.electricCar,
            "The Hybrid Car" to HowTravel.hybrid,
            "Caffeine" to HowBody.caffeine,
            "Sunscreen" to HowBody.sunscreen,
            "How Aspirin Eases Pain" to HowBody.aspirin,
            "How We See Colour" to HowBody.colour,
            "Fever" to HowBody.fever,
            "How Antibiotics Work" to HowBody.antibiotics,
            "Sore Muscles After Exercise" to HowBody.soreMuscles,
            "How Wounds Heal" to HowBody.wounds,
            "Blood Types" to HowBody.bloodTypes,
            "Hiccups" to HowBody.hiccups,
            "How Sleep Comes" to HowBody.sleep,
            "Sneezing" to HowBody.sneezing,
            "Rainbows" to HowSky.rainbow,
            "Why the Sky Is Blue" to HowSky.skyBlue,
            "Tides" to HowSky.tides,
            "The Seasons" to HowSky.seasons,
            "Snowflakes" to HowSky.snowflakes,
            "The Northern Lights" to HowSky.northernLights,
            "Nuclear Power" to HowSky.nuclear,
            "Recycling Aluminium" to HowSky.aluminium,
            "Why the Sea Is Salty" to HowSky.seaSalty,
            "How Soap Cleans" to HowHome2.soap,
            "The LED Bulb" to HowHome2.ledBulb,
            "Electricity at the Socket" to HowHome2.socket,
            "The Vacuum Cleaner" to HowHome2.vacuum,
            "The Mirror" to HowHome2.mirror,
            "The Washing Machine" to HowHome2.washingMachine,
            "Velcro" to HowHome2.velcro,
            "Glass" to HowHome2.glass,
            "Candles" to HowHome2.candle,
            "Water Towers" to HowHome2.waterTower,
            "Home Water Tanks and Pumps" to HowHome2.homePump,
            "The Tap" to HowHome2.tap,
            "Drain Traps and Vents" to HowHome2.drainTrap,
            "The Water Heater" to HowHome2.waterHeater,
            "The Septic Tank" to HowHome2.septic,
            "Water Hammer" to HowHome2.waterHammer,
            "Clean Tap Water" to HowHome2.cleanWater,
            "Kepler's Laws" to HowIdeas.kepler,
            "Spacetime Curves" to HowIdeas.spacetime,
            "Plate Tectonics" to HowIdeas.plates,
            "The Double-Slit Experiment" to HowIdeas.doubleSlit,
            "Photosynthesis" to HowIdeas.photosynthesis,
            "How Stars Shine" to HowIdeas.starsShine,
            "The Goldilocks Zone" to HowIdeas.goldilocks,
            "Deep Time" to HowIdeas.deepTime,
            "The Cosmic Calendar" to HowIdeas.cosmicCalendar,
            "Eratosthenes Measures the Earth" to HowIdeas.eratosthenes,
            "Black Holes" to HowIdeas.blackHole,
            "Heliocentrism" to HowIdeas.heliocentrism,
            "The Double Helix" to HowIdeas.doubleHelix,
            "Mass Extinctions" to HowIdeas.massExtinctions,
            "Entropy" to HowIdeas.entropy,
            "Homeostasis" to HowIdeas.homeostasis,
            "Exponential Growth" to HowIdeas2.exponential,
            "The Fibonacci Sequence" to HowIdeas2.fibonacci,
            "Fractals" to HowIdeas2.fractals,
            "Pi" to HowIdeas2.pi,
            "The Pythagorean Theorem" to HowIdeas2.pythagoras,
            "The Monty Hall Problem" to HowIdeas2.montyHall,
            "The Birthday Paradox" to HowIdeas2.birthday,
            "The Bell Curve" to HowIdeas2.bell,
            "Regression to the Mean" to HowIdeas2.regression,
            "The Law of Large Numbers" to HowIdeas2.largeNumbers,
            "The Butterfly Effect" to HowIdeas2.butterfly,
            "Binary" to HowIdeas2.binary,
            "Bayes' Theorem" to HowIdeas2.bayes,
            "The Prisoner's Dilemma" to HowIdeas2.prisoners,
            "Tit for Tat" to HowIdeas2.titForTat,
            "The Tragedy of the Commons" to HowIdeas2.commons,
            "Plato's Cave" to HowIdeas2.platoCave,
            "The Ship of Theseus" to HowIdeas2.shipTheseus,
            "Persephone and the Seasons" to HowIdeas2.persephone,
            "The Hero's Journey" to HowIdeas2.heroJourney,
            "Indra's Net" to HowIdeas2.indraNet,
            "The Forgetting Curve" to HowIdeas2.forgetting,
            "The Hedonic Treadmill" to HowIdeas2.hedonic,
            "Survivorship Bias" to HowIdeas2.survivorship,
            "Papa Bois" to HowTales.papaBois,
            "La Diablesse" to HowTales.diablesse,
            "The Soucouyant" to HowTales.soucouyant,
            "How Anansi Got the Stories" to HowTales.anansiStories,
            "The Douens" to HowTales2.douens,
            "The Lagahoo" to HowTales2.lagahoo,
            "Mama Dlo" to HowTales2.mamaDlo,
            "The Moko Jumbie" to HowTales2.mokoJumbie,
            "The Rolling Calf" to HowTales2.rollingCalf,
            "The Moongazer" to HowTales2.moongazer,
            "Gang Gang Sara" to HowTales2.gangGangSara,
            "Baba Yaga" to HowTales2.babaYaga,
            "Schrödinger's Cat" to HowIdeas3.schrodingersCat,
            "The Trolley Problem" to HowIdeas3.trolley,
            "The Doppler Effect" to HowIdeas3.doppler,
            "Murmurations" to HowIdeas3.murmurations,
            "Kintsugi" to HowIdeas3.kintsugi,
            "The Blind Men and the Elephant" to HowIdeas3.blindMen,
            "The Bridges of Königsberg" to HowIdeas3.konigsberg,
            "Sisyphus" to HowIdeas3.sisyphus,
            // END
        )
    }

    /** Seconds into the current step (see [stepOf]). */
    internal fun inStep(t: Float, start: Float, each: Float): Float = if (t < start) 0f else (t - start) % each

    /** Seconds into the loop after the draw-in, and the step it is on, for a loop of [n] steps of [each] seconds. */
    internal fun stepOf(t: Float, start: Float, each: Float, n: Int): Int = if (t < start) -1 else (((t - start) / each).toInt() % n)

    // ---- Music and sound ----------------------------------------------------------------------------------

    private val loudspeaker = HowScene { t ->
        val intro = ez(t / 1.6f)
        val tt = max(0f, t - 1.6f)
        fun sig(x: Float) = (sin(x * 2 * PF * 1.1f) * 0.7f + sin(x * 2 * PF * 2.6f) * 0.3f)
        val d = 7f * sig(tt) * seg(t, 1.6f, 2.2f)
        val step = stepOf(t, 1.8f, 2.2f, 5)
        seed = 1
        // wires, and the signal travelling along them
        line(8f, 118f, 70f, 118f, frac = intro, w = 1.6f)
        line(8f, 142f, 70f, 142f, frac = intro, w = 1.6f)
        if (t > 1.6f) {
            val wave = (0..20).map { i -> val x = 8f + i * 3.1f; androidx.compose.ui.geometry.Offset(x, 104f - 9f * sig(tt - (70f - x) / 60f)) }
            line(wave, acc, w = if (step == 0) 2.4f else 1.6f, amp = .8f, alpha = if (step == 0) 1f else .6f)
        }
        label("signal", 10f, 92f, if (step == 0) acc else ink, alpha = seg(t, 1.7f, 2.1f))
        // the magnet, a pot with a pole in the middle
        line(78f, 82f, 118f, 82f, 118f, 96f, 96f, 96f, 96f, 164f, 118f, 164f, 118f, 178f, 78f, 178f, 78f, 82f, frac = intro)
        line(100f, 118f, 124f, 118f, 124f, 142f, 100f, 142f, frac = intro, w = 1.6f)
        hatch(80f, 84f, 14f, 92f, frac = intro)
        label("magnet", 62f, 204f, if (step == 2) acc else ink, alpha = seg(t, 1.9f, 2.3f))
        // the coil, which moves with the signal
        val cx = 126f + d
        val coilOn = step == 1 || step == 2
        line((0..10).map { i -> androidx.compose.ui.geometry.Offset(cx + if (i % 2 == 1) 6f else 0f, 110f + i * 4f) }, if (coilOn) acc else ink, w = 2.2f, frac = intro, amp = .8f)
        label("coil", 128f, 72f, if (coilOn) acc else ink, alpha = seg(t, 2.0f, 2.4f))
        if (t > 1.6f) arrow(128f, 76f, cx + 3f, 106f, mut, alpha = seg(t, 2.0f, 2.4f) * .8f)
        if (step == 2) { arrow(cx + 12f, 186f, cx + 30f, 186f, acc); arrow(cx + 8f, 186f, cx - 10f, 186f, acc) }
        // the cone, moving with the coil
        val cc = if (step == 3) acc else ink
        line(cx + 6f, 108f, cx + 70f, 42f, cx + 76f, 38f, frac = intro, col = cc, w = 2.2f)
        line(cx + 6f, 152f, cx + 70f, 218f, cx + 76f, 222f, frac = intro, col = cc, w = 2.2f)
        line(arc(cx + 79f, 30f, 8f, PF * .6f, PF * 1.4f, 8), cc, w = 1.4f, frac = intro)
        line(arc(cx + 79f, 230f, 8f, PF * .6f, PF * 1.4f, 8), cc, w = 1.4f, frac = intro)
        // the basket, fixed
        line(118f, 82f, 198f, 26f, frac = intro, col = mut, w = 1.2f)
        line(118f, 178f, 198f, 234f, frac = intro, col = mut, w = 1.2f)
        label("cone", 214f, 240f, cc, alpha = seg(t, 2.1f, 2.5f))
        // the air: pressure fronts leaving the cone
        if (t > 1.6f) {
            for (k in 0 until 5) {
                val age = (tt * 1.1f + k / 5f) % 1f
                val r = 40f + age * 120f
                line(arc(140f, 130f, r, -.55f, .55f, 14).filter { it.x > 205f }, if (step == 4) acc else ink, w = 1.6f, alpha = (1f - age) * seg(t, 1.8f, 2.6f) * .9f, amp = 1.2f, single = true, k = k * 9)
            }
            label("air → sound", 236f, 40f, if (step == 4) acc else ink, alpha = seg(t, 2.2f, 2.6f))
        }
        step
    }

    private val echoes = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 2
        line(6f, 206f, 244f, 206f, frac = intro, w = 1.6f)
        // a person, hand to mouth
        line(arc(40f, 128f, 10f), frac = intro)
        line(40f, 138f, 40f, 176f, 30f, 204f, frac = intro)
        line(40f, 176f, 50f, 204f, frac = intro)
        line(40f, 150f, 26f, 166f, frac = intro)
        line(40f, 150f, 30f, 140f, 34f, 132f, frac = intro)
        // the cliff
        line(262f, 206f, 250f, 170f, 258f, 150f, 246f, 120f, 256f, 96f, 250f, 70f, 266f, 46f, 330f, 40f, frac = intro, w = 2.2f)
        for (i in 0 until 9) line(262f + i * 8f, 52f + (i % 3) * 4f, 262f + i * 8f - 10f, 200f, frac = intro, col = mut, w = 1f, single = true, alpha = .6f, k = i)
        if (t > 1.4f) {
            val a = seg(t, 1.4f, 1.9f)
            arrow(120f, 226f, 52f, 226f, mut, a); arrow(150f, 226f, 244f, 226f, mut, a)
            label("100 m", 135f, 232f, mut, 18f, a, align = 0)
        }
        if (t <= 1.8f) return@HowScene -1
        // the shout goes out in 1.5 s and comes back by 3 s: 0.6 s slowed down five times
        val u = (t - 1.8f) % 5f
        var step = 0
        if (u < .6f) label("Hey!", 56f, 118f, acc, 22f, 1f - seg(u, .45f, .6f))
        val go = u / 1.5f
        val back = (u - 1.5f) / 1.5f
        if (u >= .2f && u < 1.5f) {
            step = if (u < .6f) 0 else 1
            for (k in 0 until 3) {
                val x = 52f + go * 196f - k * 12f
                if (x > 50f && x < 250f) line(arc(x - 30f, 128f, 30f, -.6f, .6f, 10), acc, w = 2f, alpha = 1f - k * .28f, single = k > 0, k = k)
            }
        }
        if (u >= 1.4f && u < 1.9f) step = 2
        if (u >= 1.5f && u < 3f) {
            if (u >= 1.9f) step = 3
            for (k in 0 until 3) {
                val x = 248f - back * 196f + k * 12f
                if (x > 52f && x < 250f) line(arc(x + 30f, 128f, 30f, PF - .6f, PF + .6f, 10), acc, w = 2f, alpha = (1f - k * .28f) * .75f, single = k > 0, k = k + 5)
            }
        }
        if (u >= 1.4f && u < 1.8f) {
            line(244f, 98f, 238f, 92f, col = acc, w = 1.6f); line(246f, 128f, 238f, 128f, col = acc, w = 1.6f); line(244f, 158f, 238f, 164f, col = acc, w = 1.6f)
        }
        if (u >= 3f) {
            step = 4
            val f = 1f - seg(u, 4.2f, 4.9f)
            label("…hey!", 58f, 104f, acc, 20f, f * .8f)
            line(arc(30f, 124f, 5f, PF * .6f, PF * 1.5f, 8), acc, w = 1.4f, alpha = f)
        }
        // the stopwatch
        val secs = min(.6f, max(0f, (u - .2f) / 2.8f * .6f))
        line(arc(100f, 40f, 20f), w = 1.8f); line(100f, 20f, 100f, 14f, w = 1.8f); line(94f, 12f, 106f, 12f, w = 1.8f)
        val a = -PF / 2 + secs / .6f * PF * 1.6f
        line(100f, 40f, 100f + kotlin.math.cos(a) * 14f, 40f + sin(a) * 14f, col = acc, w = 2f, single = true)
        label(String.format(Locale.US, "%.1f s", secs), 128f, 47f, if (step >= 3) acc else ink, 22f)
        label("slowed down 5×", 128f, 66f, mut, 15f)
        step
    }

    // ---- Around the home ----------------------------------------------------------------------------------

    private val lightningRod = HowScene { t ->
        val intro = ez(t / 1.6f)
        seed = 3
        val run = t > 1.8f
        val u = if (run) (t - 1.8f) % 5.2f else -1f
        val strike = run && u >= 1f && u < 1.25f
        if (strike) wash(acc, .18f * (1f - (u - 1f) / .25f))
        // the cloud, drifting a little
        val drift = sin(t * .6f) * 3f
        line(118f + drift, 46f, 218f + drift, 46f, frac = intro)
        listOf(Triple(132f, 34f, 12f), Triple(156f, 26f, 16f), Triple(184f, 28f, 14f), Triple(206f, 36f, 10f)).forEachIndexed { i, (x, y, r) ->
            line(arc(x + drift, y + 6f, r, PF * .95f, PF * 2.05f, 12), frac = intro, k = i * 7)
        }
        if (run && u < 1f) for (i in 0 until 4) label("−", 140f + i * 20f + drift, 44f, acc, 20f, min(1f, u * 2f))
        // the house, with a lamp lit inside
        line(rect(150f, 150f, 120f, 56f), frac = intro)
        line(140f, 152f, 210f, 110f, 280f, 152f, frac = intro, w = 2.2f)
        line(rect(176f, 164f, 26f, 22f), frac = intro, w = 1.4f)
        dot(189f, 175f, 6f, acc, .35f * intro)
        line(rect(226f, 174f, 18f, 32f), frac = intro, w = 1.4f)
        line(6f, 206f, 326f, 206f, frac = intro, w = 1.6f)
        hatch(6f, 208f, 320f, 30f, gap = 12f, alpha = .35f, frac = intro)
        // the rod, and the conductor down the outside
        val cond = pts(210f, 86f, 246f, 110f, 282f, 134f, 286f, 140f, 286f, 206f, 286f, 226f)
        line(210f, 110f, 210f, 80f, frac = intro, w = 2.6f, col = if (run && u >= .9f && u < 1.6f) acc else ink)
        line(cond, ink, w = 2.2f, frac = intro)
        if (t > 1.4f) {
            label("rod", 216f, 92f, alpha = seg(t, 1.4f, 1.8f))
            label("conductor", 292f, 150f, size = 16f, alpha = seg(t, 1.5f, 1.9f), rot = 90f)
        }
        if (!run) return@HowScene -1
        var step = 0
        if (u >= 1f && u < 1.5f) step = 1
        if (u >= .95f && u < 1.35f) {
            val b = pts(176f + drift, 48f, 190f, 60f, 180f, 64f, 204f, 72f, 196f, 74f, 210f, 80f)
            line(b, acc, w = 3f, frac = seg(u, .95f, 1.05f), amp = 2.2f)
            line(b, bright, w = 1.2f, frac = seg(u, .95f, 1.05f), single = true, amp = 2f)
        }
        if (u >= 1.3f && u < 2.6f) {
            step = 2
            val f = seg(u, 1.3f, 2.5f)
            line(cond, acc, w = 3.2f, frac = f, alpha = .95f)
            val h = along(cond, f)
            dot(h.x, h.y, 4.5f, acc, .9f); dot(h.x, h.y, 10f, acc, .25f)
        }
        if (u >= 2.5f && u < 4f) {
            step = 3
            val f = seg(u, 2.5f, 3.2f)
            val fade = 1f - seg(u, 3.4f, 4f)
            listOf(
                pts(286f, 226f, 262f, 236f, 240f, 240f), pts(286f, 226f, 276f, 242f), pts(286f, 226f, 300f, 240f, 318f, 244f),
                pts(286f, 226f, 292f, 246f), pts(262f, 236f, 252f, 246f), pts(300f, 240f, 310f, 248f),
            ).forEachIndexed { k, r -> line(r, acc, w = 1.8f, frac = f, alpha = fade, k = k * 5) }
            line(cond.takeLast(2), acc, w = 3f, alpha = fade)
        }
        if (u >= 3.8f) {
            step = 4
            val a = seg(u, 3.8f, 4.1f) * (1f - seg(u, 5f, 5.2f))
            label("spared", 96f, 182f, acc, 20f, a)
            arrow(140f, 178f, 172f, 176f, acc, a)
        }
        step
    }
}

internal fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Points zigzagging [n] times from ([x0], [y0]) to ([x1], [y1]), [amp] to each side. */
internal fun zig(x0: Float, y0: Float, x1: Float, y1: Float, n: Int, amp: Float): List<androidx.compose.ui.geometry.Offset> {
    val dx = x1 - x0; val dy = y1 - y0
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(0.001f)
    val nx = -dy / len; val ny = dx / len
    return List(n * 2 + 1) { i ->
        val f = i / (n * 2f)
        val side = if (i == 0 || i == n * 2) 0f else if (i % 2 == 1) amp else -amp
        androidx.compose.ui.geometry.Offset(x0 + dx * f + nx * side, y0 + dy * f + ny * side)
    }
}

/** A sine wave from [x0] to [x1] around [y], [cycles] waves long, shifted by [phase] (in waves). */
internal fun sineLine(x0: Float, x1: Float, y: Float, amp: Float, cycles: Float, phase: Float, n: Int = 40) =
    List(n + 1) { i -> val f = i / n.toFloat(); androidx.compose.ui.geometry.Offset(lerpF(x0, x1, f), y + amp * sin((f * cycles + phase) * 2 * PF)) }

/** A flickering flame [h] tall standing on ([x], [y]). */
internal fun HandPen.flame(x: Float, y: Float, h: Float, t: Float, k: Int, col: androidx.compose.ui.graphics.Color = acc, alpha: Float = 1f) {
    val f = 1f + 0.18f * sin(t * 11f + k * 1.7f)
    val hh = h * f
    line(pts(x - 6f, y, x - 7f, y - hh * .45f, x + sin(t * 9f + k) * 2.5f, y - hh, x + 7f, y - hh * .45f, x + 6f, y, x - 6f, y), col, w = 1.6f, alpha = alpha, k = k * 3)
}

/** A small music note (a filled head and a stem with a flag). */
internal fun HandPen.musicNote(x: Float, y: Float, col: androidx.compose.ui.graphics.Color = acc, alpha: Float = 1f) {
    dot(x, y, 3.6f, col, alpha)
    line(x + 3.2f, y, x + 3.2f, y - 15f, x + 9f, y - 10f, col = col, w = 1.6f, alpha = alpha, single = true)
}

/** A water molecule: a big oxygen and two small hydrogens, turned to [a] radians. */
internal fun HandPen.molecule(x: Float, y: Float, a: Float, col: androidx.compose.ui.graphics.Color = ink, alpha: Float = 1f) {
    line(arc(x, y, 6f, n = 14), col, w = 1.5f, alpha = alpha, single = true)
    for (side in listOf(-1f, 1f)) {
        val b = a + side * 0.9f
        val hx = x + kotlin.math.cos(b) * 10f; val hy = y + sin(b) * 10f
        line(arc(hx, hy, 3.4f, n = 10), col, w = 1.3f, alpha = alpha, single = true)
    }
}
