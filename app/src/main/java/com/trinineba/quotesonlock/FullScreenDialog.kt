package com.trinineba.quotesonlock

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** The least room kept below a full-screen pop-up's content, even when the phone reports no navigation bar. */
internal val MIN_BOTTOM_CLEARANCE = 24.dp

/**
 * A pop-up that fills the screen, drawing behind the status bar and the phone's own buttons or gesture bar. [content]
 * gets the padding that keeps it clear of them.
 *
 * Some phones tell a pop-up's window nothing about the bars, so each bar's height is the larger of what the pop-up is
 * told and what the screen behind it was told, and the bottom never drops below [MIN_BOTTOM_CLEARANCE].
 */
@Composable
internal fun FullScreenDialog(onDismissRequest: () -> Unit, content: @Composable (PaddingValues) -> Unit) {
    val density = LocalDensity.current
    val outerTop = WindowInsets.statusBars.getTop(density)
    val outerBottom = WindowInsets.navigationBars.getBottom(density)
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val top = maxOf(WindowInsets.statusBars.getTop(density), outerTop)
        val bottom = maxOf(WindowInsets.navigationBars.getBottom(density), outerBottom)
        val bars = with(density) { barPadding(top.toDp(), bottom.toDp()) }
        content(bars)
    }
}

/** The padding for status and navigation bars of [top] and [bottom], with the bottom at least [MIN_BOTTOM_CLEARANCE]. */
internal fun barPadding(top: Dp, bottom: Dp): PaddingValues = PaddingValues(top = top, bottom = maxOf(bottom, MIN_BOTTOM_CLEARANCE))
