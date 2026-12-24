package com.trinineba.quotesonlock

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.rules.ExternalResource

/**
 * Tells Compose of changes to its state while a screen test runs. Compose has one messenger of its own for this in the whole
 * process, and it waits for ever if a test ended with its message still on the way: Robolectric clears the queue between
 * tests. Every screen after that would "never get idle", in whichever test came next.
 */
class StateNotices : ExternalResource() {
    private var watch: ObserverHandle? = null

    override fun before() {
        val main = Handler(Looper.getMainLooper())
        Snapshot.sendApplyNotifications()
        watch = Snapshot.registerGlobalWriteObserver { main.post { Snapshot.sendApplyNotifications() } }
    }

    override fun after() { watch?.dispose() }
}
