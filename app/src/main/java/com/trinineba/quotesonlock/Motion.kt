package com.trinineba.quotesonlock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Whether the moving themes may move. They hold still while the phone is in battery saver, and when the person has
 * turned animations off (Settings › Accessibility › Remove animations, which sets the animator scale to 0). The
 * person's own "make it move" switch still applies on top of this. On an older or low-memory phone they start still
 * without asking, since a moving picture there costs smoothness everywhere else; the person can set them moving.
 */
object Motion {
    enum class Hold { NONE, BATTERY_SAVER, ANIMATIONS_OFF, OLDER_PHONE }

    private val state = MutableStateFlow(Hold.NONE)
    val hold: StateFlow<Hold> get() = state

    private var registered = false

    /** Why moving themes are held still right now, read fresh from the phone. */
    fun check(context: Context): Hold {
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val scale = runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        return when {
            power?.isPowerSaveMode == true -> Hold.BATTERY_SAVER
            scale == 0f -> Hold.ANIMATIONS_OFF
            olderPhone(context) -> Hold.OLDER_PHONE
            else -> Hold.NONE
        }
    }

    /** Before Android 12, marked low on memory by the phone, or under 3 GB of memory in all. */
    fun olderPhone(context: Context): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return false
        if (am.isLowRamDevice) return true
        val total = runCatching { android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem }.getOrDefault(0L)
        return total in 1 until (3L shl 30)
    }

    /** The person's choice for [hold]: "ask" (not decided yet), "still" or "move". */
    fun choice(context: Context, hold: Hold): String =
        if (hold == Hold.NONE) "move"
        else QuotePrefs(context).raw.getString("motion_choice_" + hold.name, if (hold == Hold.OLDER_PHONE) "still" else "ask") ?: "ask"

    /** Remembers the choice for [hold] and lets every screen and the wallpaper follow it at once. */
    fun choose(context: Context, hold: Hold, value: String) {
        QuotePrefs(context).raw.edit().putString("motion_choice_" + hold.name, value).apply()
        choices.value++
    }

    /** Bumped whenever a choice changes, so screens can recompose. */
    val choices = MutableStateFlow(0)

    /** True when themes may move now: nothing is holding them, or the person chose to keep them moving. */
    fun allowed(context: Context): Boolean = check(context).let { it == Hold.NONE || choice(context, it) == "move" }

    /** Starts following battery saver; call again when the app returns to the front (the animation setting has no broadcast). */
    fun refresh(context: Context) {
        val app = context.applicationContext
        state.value = check(app)
        if (!registered) {
            registered = true
            androidx.core.content.ContextCompat.registerReceiver(
                app,
                object : BroadcastReceiver() {
                    override fun onReceive(c: Context, intent: Intent) { state.value = check(c) }
                },
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
    }

    /** What the mode is, for the prompt and Appearance. */
    fun modeName(hold: Hold): String = when (hold) {
        Hold.BATTERY_SAVER -> "battery saver is on"
        Hold.ANIMATIONS_OFF -> "animations are turned off on your phone"
        Hold.OLDER_PHONE -> "on this phone"
        Hold.NONE -> ""
    }
}
