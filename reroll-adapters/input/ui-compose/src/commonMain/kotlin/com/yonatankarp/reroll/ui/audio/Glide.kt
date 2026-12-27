package com.yonatankarp.reroll.ui.audio

import kotlin.math.exp

/**
 * A level that moves toward its [target] frame by frame, ever more slowly, closing about two thirds of the way in
 * [seconds], so a change of volume never clicks.
 */
internal class Glide(var value: Float, seconds: Float) {
    var target: Float = value
    private val share = 1f - exp(-1f / (seconds * RATE))

    /** The level at the next frame. */
    fun next(): Float {
        value += (target - value) * share
        return value
    }
}

/** Frames a second, at which every sound is mixed. */
const val RATE = 48_000
