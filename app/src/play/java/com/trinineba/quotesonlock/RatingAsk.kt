package com.trinineba.quotesonlock

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/** Google Play's own rating card, shown over the app; nothing is sent by the app itself. */
internal object RatingAsk {
    fun ask(activity: Activity) {
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful) manager.launchReviewFlow(activity, request.result)
        }
    }
}
