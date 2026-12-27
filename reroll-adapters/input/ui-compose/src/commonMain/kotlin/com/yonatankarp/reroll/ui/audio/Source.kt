package com.yonatankarp.reroll.ui.audio

/** A sound the mixer plays, frame by frame, in stereo at 48,000 frames a second. */
fun interface Source {
    /**
     * Writes the next [frames] frames to the start of [into], the left and right samples of each side by side, each
     * between -1 and 1: how many it wrote, fewer only once the sound has ended.
     */
    fun read(into: FloatArray, frames: Int): Int
}
