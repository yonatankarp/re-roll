package com.yonatankarp.reroll.ui.audio

/**
 * A sound line that takes half of each block it is given without saying it failed, as Java's own does when its device
 * fails, counting the blocks it was given and the times it was let go.
 */
internal class ShortLine : SoundLine {
    var given = 0
    var released = 0

    override fun write(bytes: ByteArray): Int {
        given += 1
        return bytes.size / 2
    }

    override fun release() {
        released += 1
    }
}
