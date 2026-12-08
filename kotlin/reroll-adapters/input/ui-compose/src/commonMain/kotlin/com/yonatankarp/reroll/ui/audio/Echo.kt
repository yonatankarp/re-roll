package com.yonatankarp.reroll.ui.audio

/**
 * The stone of a cave or a hall: what goes in is heard at once, and again a little under a quarter of a second later,
 * and again after that, duller and quieter each time.
 */
internal class Echo {
    private val line = FloatArray((DELAY * RATE).toInt())
    private val dull = Biquad(Biquad.Kind.LowPass, DULL)
    private var at = 0

    /** The sample heard for the next one in, [sample], with what comes back from the stone. */
    fun next(sample: Float): Float {
        val back = dull.next(line[at]) * FEEDBACK
        line[at] = sample + back
        at = (at + 1) % line.size
        return sample + back
    }

    private companion object {
        const val DELAY = 0.23f
        const val FEEDBACK = 0.4f
        const val DULL = 1800f
    }
}
