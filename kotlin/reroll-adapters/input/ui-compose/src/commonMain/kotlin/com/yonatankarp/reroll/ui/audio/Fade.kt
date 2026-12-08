package com.yonatankarp.reroll.ui.audio

/** A level that moves in a straight line to a new one over a number of frames, as a sound fades in or out. */
internal class Fade(private var value: Float) {
    private var from = value
    private var target = value
    private var frames = 0
    private var gone = 0

    /** Whether the level has come to where it was last sent. */
    val still: Boolean get() = gone == frames

    /** The level at the next frame. */
    fun next(): Float {
        if (gone < frames) {
            gone += 1
            value = from + (target - from) * gone / frames
        }
        return value
    }

    /** Moves from where it is to [target] over [seconds], at once when that is none. */
    fun to(target: Float, seconds: Float) {
        from = value
        this.target = target
        frames = (seconds * RATE).toInt()
        gone = 0
        if (frames == 0) value = target
    }
}
