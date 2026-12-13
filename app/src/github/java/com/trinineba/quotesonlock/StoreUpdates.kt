package com.trinineba.quotesonlock

import android.app.Activity

/** The GitHub build is not on Google Play; it has its own updater ([Updater]), so the Play update card never shows. */
@Suppress("UNUSED_PARAMETER")
internal object StoreUpdates {
    fun check(activity: Activity) = Unit
    fun start(activity: Activity) = Unit
    fun finish(activity: Activity) = Unit
    fun onResult(requestCode: Int, resultCode: Int) = Unit
}
