package com.yonatankarp.reroll.ui.audio

import kotlin.math.PI
import kotlin.math.sin

/** A slow wobble around nothing, [depth] either way, [rate] times a second, starting on its way up. */
internal class Sway(private val rate: Float, private val depth: Float) {
    private var phase = 0.0

    /** How far off the wobble is at the next frame. */
    fun next(): Float {
        val off = depth * sin(2 * PI * phase)
        phase = (phase + rate / RATE) % 1.0
        return off.toFloat()
    }
}
