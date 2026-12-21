package com.yonatankarp.reroll.ui.audio

/**
 * A sound that holds one [sample] in both channels for [frames] frames, then ends; it counts the frames it was asked
 * for, and, when [breaking], throws on its first read, as a sound that cannot be played.
 */
class SteadySource(private val sample: Float, private var frames: Int = Int.MAX_VALUE, private val breaking: Boolean = false) : Source {
    var asked = 0
        private set

    override fun read(into: FloatArray, frames: Int): Int {
        check(!breaking) { "This sound cannot be played" }
        asked += frames
        val count = minOf(frames, this.frames)
        into.fill(sample, 0, count * 2)
        this.frames -= count
        return count
    }
}
