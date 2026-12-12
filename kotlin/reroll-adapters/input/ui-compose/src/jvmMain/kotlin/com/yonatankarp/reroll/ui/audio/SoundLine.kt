package com.yonatankarp.reroll.ui.audio

/** A line out to the speakers, fed until it is released. */
internal interface SoundLine {
    /** Takes a block of 16-bit sound and tells how many of its bytes it took. */
    fun write(bytes: ByteArray): Int

    /** Lets the line go. */
    fun release()
}
