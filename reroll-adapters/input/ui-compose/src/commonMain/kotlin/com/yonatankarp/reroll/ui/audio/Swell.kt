package com.yonatankarp.reroll.ui.audio

import kotlin.math.pow

/**
 * The level of a short sound: rising from a whisper to [peak] over [attack] seconds, falling back to the whisper by
 * [length] seconds, each part along a curve as an ear hears a steady change, and fading on below hearing a moment
 * before it ends.
 */
internal class Swell(peak: Float, attack: Float, length: Float) {
    private val rise = (attack * RATE).toInt().coerceAtLeast(1)
    private val fall = (length * RATE).toInt().coerceAtLeast(rise + 1)
    private val up = (peak / WHISPER).toDouble().pow(1.0 / rise)
    private val down = (WHISPER / peak).toDouble().pow(1.0 / (fall - rise))
    private val last = fall + (TAIL * RATE).toInt()
    private var level = WHISPER.toDouble()
    private var frame = 0

    /** Whether the sound has ended. */
    val ended: Boolean get() = frame >= last

    /** The level at the next frame. */
    fun next(): Float {
        val now = level.toFloat()
        level *= if (frame < rise) up else down
        frame += 1
        return now
    }

    private companion object {
        const val WHISPER = 0.0001f
        const val TAIL = 0.05f
    }
}
