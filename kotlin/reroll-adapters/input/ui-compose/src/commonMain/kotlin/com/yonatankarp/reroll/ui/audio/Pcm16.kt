package com.yonatankarp.reroll.ui.audio

import kotlin.math.roundToInt

/**
 * The [samples] as a speaker takes them: each cut to between -1 and 1, so a mix too loud clips rather than wraps round
 * to its opposite, one that is not a number silent, then as a 16-bit whole number, its low byte first.
 */
fun toPcm16(samples: FloatArray): ByteArray {
    val bytes = ByteArray(samples.size * 2)
    for (at in samples.indices) {
        val sample = if (samples[at].isNaN()) 0 else (samples[at].coerceIn(-1f, 1f) * PEAK).roundToInt()
        bytes[at * 2] = sample.toByte()
        bytes[at * 2 + 1] = (sample shr 8).toByte()
    }
    return bytes
}

private const val PEAK = 32767f
