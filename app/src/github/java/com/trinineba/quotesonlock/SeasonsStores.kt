package com.trinineba.quotesonlock

import android.app.Activity
import android.content.Context

/** The GitHub build has no store: the Seasons pass is sold only through Google Play. */
object SeasonsStores {
    fun create(context: Context): SeasonsStore = object : SeasonsStore {
        override val available = false
        override fun refresh(context: Context) = Unit
        override fun price(context: Context, onPrice: (String?) -> Unit) = onPrice(null)
        override fun buy(activity: Activity) = Unit
    }
}
