package com.yonatankarp.reroll.ui.audio

/**
 * A sound line that takes each block whole, as a device that answers does, counting the blocks it was given and the
 * times it was let go, and telling [full] once it has been given [blocks] of them.
 */
internal class WholeLine(private val blocks: Int, private val full: () -> Unit) : SoundLine {
    var given = 0
    var released = 0

    override fun write(bytes: ByteArray): Int {
        given += 1
        if (given == blocks) full()
        return bytes.size
    }

    override fun release() {
        released += 1
    }
}
