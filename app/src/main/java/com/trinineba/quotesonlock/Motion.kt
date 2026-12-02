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
 * person's own "make it move" switch still applies on top of this.
 */
object Motion {
    enum class Hold { NONE, BATTERY_SAVER, ANIMATIONS_OFF }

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
            else -> Hold.NONE
        }
    }

    /** True when the phone allows movement now. */
    fun allowed(context: Context): Boolean = check(context) == Hold.NONE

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

    /** A short note for Appearance, or null when nothing is holding the themes still. */
    fun note(hold: Hold): String? = when (hold) {
        Hold.BATTERY_SAVER -> "Held still while battery saver is on."
        Hold.ANIMATIONS_OFF -> "Held still because animations are turned off in your phone's settings."
        Hold.NONE -> null
    }
}
