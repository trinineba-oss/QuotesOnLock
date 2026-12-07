package com.trinineba.quotesonlock

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A promise kept by a test: no ads anywhere, and the lock screen, widgets and live wallpaper never show anything
 * but the quote, not even an offer for the seasons pass. Ads and nagging are the top reasons people leave quote apps.
 */
class NoAdsTest {
    private val adLibraries = listOf(
        "play-services-ads", "com.google.android.gms:play-services-ads", "admob", "applovin", "unity3d.ads", "com.unity3d",
        "ironsource", "facebook.android:audience", "audience-network", "vungle", "chartboost", "inmobi", "mbridge", "pangle",
        "bytedance", "startapp", "adcolony", "appodeal", "fyber", "mopub", "play-services-ads-identifier",
    )

    @Test fun noAdLibraries() {
        val gradle = (File("build.gradle.kts").readText() + File("../build.gradle.kts").readText()).lowercase()
        val found = adLibraries.filter { it.lowercase() in gradle }
        assertTrue("ad libraries in the build: $found", found.isEmpty())
    }

    @Test fun noAdvertisingId() {
        File("src").walkTopDown().filter { it.name == "AndroidManifest.xml" }.forEach { manifest ->
            assertTrue("${manifest.path} asks for the advertising ID", "AD_ID" !in manifest.readText())
        }
    }

    @Test fun lockScreenWidgetsAndWallpaperShowOnlyTheQuote() {
        val surfaces = listOf("QuoteNotifier.kt", "QuoteWidget.kt", "QuoteWallpaperService.kt")
        val selling = listOf("Seasons", "SeasonPass", "paywall", "Upgrade", "Subscribe", "subscription", "Billing", "purchase")
        val dir = File("src/main/java/com/trinineba/quotesonlock")
        surfaces.forEach { name ->
            val code = File(dir, name).readText()
            val found = selling.filter { it in code }
            assertTrue("$name mentions $found: the lock screen and widgets must never sell anything", found.isEmpty())
        }
    }
}
