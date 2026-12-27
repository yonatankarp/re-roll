package com.yonatankarp.reroll.ui.dice

import kotlin.math.roundToInt

/**
 * A die's total rising out of its roll, [rise] of the way through (0 to 1): first what was added flies onto the die
 * ([flown], 0 to 1) while its face still shows the [natural] roll, then the face counts a whole number at a time to the
 * [total] ([written]). With nothing added, or none told, the face shows the roll throughout and nothing flies.
 */
internal data class Rise(val flown: Float, val written: Int) {
    companion object {
        fun of(natural: Int, total: Int?, rise: Float): Rise {
            if (total == null || total == natural) return Rise(1f, natural)
            val counted = ((rise - FLIGHT) / (1 - FLIGHT)).coerceIn(0f, 1f)
            return Rise((rise / FLIGHT).coerceAtMost(1f), natural + ((total - natural) * counted).roundToInt())
        }

        /** The share of the rise the bonus takes to fly onto the die, before the face counts. */
        private const val FLIGHT = 0.4f
    }
}
