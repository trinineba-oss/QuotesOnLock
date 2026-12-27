package com.trinineba.quotesonlock

import android.content.Context
import android.media.MediaPlayer

/**
 * The calming sounds and the recorded voice. Each sound is a folder of its own under packs/ (snd_rain, snd_waves …), and
 * the voice lines are one more, so a build can carry them inside the app or leave them for Google Play to deliver.
 */
object AudioFiles {
    /** Points [player] at the recording [path], such as "sounds/rain.webm". Throws when it isn't on the phone. */
    fun feed(context: Context, player: MediaPlayer, path: String) {
        context.assets.openFd(path).use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
    }
}
