package com.trinineba.quotesonlock

import android.app.Activity

/** The GitHub build is not on Google Play, so there is no rating to ask for. */
internal object RatingAsk {
    @Suppress("UNUSED_PARAMETER")
    fun ask(activity: Activity) = Unit
}
