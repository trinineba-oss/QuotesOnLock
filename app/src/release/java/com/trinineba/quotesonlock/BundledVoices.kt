package com.trinineba.quotesonlock

import android.content.Context

/** This build has no voice of its own: reading aloud uses the phone's voices. (The test build has Piper voices.) */
object BundledVoices {
    @Suppress("UNUSED_PARAMETER")
    fun get(context: Context): BundledVoice? = null
}
