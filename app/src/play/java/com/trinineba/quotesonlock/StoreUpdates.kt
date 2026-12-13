package com.trinineba.quotesonlock

import android.app.Activity
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Google Play's in-app updates, the flexible kind: Play downloads the new version in the background while the app stays
 * usable, then the app restarts into it. Everything goes through the Play Store app on the phone; the app sends nothing.
 * Only installs that came from Play are offered updates.
 */
internal object StoreUpdates {
    private const val REQUEST = 4711
    private var manager: AppUpdateManager? = null

    private val listener = InstallStateUpdatedListener { s ->
        StoreUpdate.state.value = when (s.installStatus()) {
            InstallStatus.PENDING, InstallStatus.DOWNLOADING ->
                StoreUpdate.State.Downloading(StoreUpdate.progress(s.bytesDownloaded(), s.totalBytesToDownload()))
            InstallStatus.DOWNLOADED -> StoreUpdate.State.Ready
            InstallStatus.INSTALLED -> StoreUpdate.State.None
            // Cancelled or failed: offer it again, as it still waits on Play.
            InstallStatus.CANCELED, InstallStatus.FAILED -> StoreUpdate.State.Available
            else -> StoreUpdate.state.value
        }
    }

    private fun manager(activity: Activity): AppUpdateManager =
        manager ?: AppUpdateManagerFactory.create(activity.applicationContext).also { it.registerListener(listener); manager = it }

    /** Asks Play whether a newer version is waiting, or one already downloaded. Each time the app comes to the front. */
    fun check(activity: Activity) {
        runCatching {
            manager(activity).appUpdateInfo.addOnSuccessListener { info ->
                StoreUpdate.state.value = when {
                    info.installStatus() == InstallStatus.DOWNLOADED -> StoreUpdate.State.Ready
                    info.installStatus() == InstallStatus.DOWNLOADING || info.installStatus() == InstallStatus.PENDING ->
                        StoreUpdate.State.Downloading(StoreUpdate.progress(info.bytesDownloaded(), info.totalBytesToDownload()))
                    info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) ->
                        StoreUpdate.State.Available
                    else -> StoreUpdate.State.None
                }
            }
        }
    }

    /** Starts the download. Play shows its own short confirmation first. */
    fun start(activity: Activity) {
        runCatching {
            val m = manager(activity)
            m.appUpdateInfo.addOnSuccessListener { info ->
                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                    StoreUpdate.state.value = StoreUpdate.State.Downloading(null)
                    @Suppress("DEPRECATION")
                    m.startUpdateFlowForResult(info, activity, AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE), REQUEST)
                }
            }
        }
    }

    /** Installs the downloaded update; the app restarts into the new version. */
    fun finish(activity: Activity) {
        runCatching { manager(activity).completeUpdate() }
    }

    /** "Not now" on Play's own confirmation puts the card back to its offer. */
    fun onResult(requestCode: Int, resultCode: Int) {
        if (requestCode == REQUEST && resultCode != Activity.RESULT_OK && StoreUpdate.state.value is StoreUpdate.State.Downloading) {
            StoreUpdate.state.value = StoreUpdate.State.Available
        }
    }
}
