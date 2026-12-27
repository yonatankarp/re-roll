package com.yonatankarp.reroll.dnd.monster

import kotlin.jvm.JvmInline

/**
 * A stat block's challenge rating as it prints it: 0, 1/8, 1/4 or 1/2 ([BELOW_ONE]), or a whole number from 1 to
 * [HIGHEST]. A fraction is kept as its decimal, 1/8 as 0.125.
 */
@JvmInline
value class Challenge(val rating: Double) {
    init {
        require(rating in BELOW_ONE || rating % 1.0 == 0.0 && rating in 1.0..HIGHEST.toDouble()) {
            "A challenge rating is 0, 1/8, 1/4, 1/2 or a whole number from 1 to $HIGHEST, not $rating"
        }
    }

    companion object {
        /** The ratings below 1 a stat block prints: 0, 1/8, 1/4 and 1/2. */
        val BELOW_ONE: List<Double> = listOf(0.0, 0.125, 0.25, 0.5)

        /** The highest challenge rating printed. */
        const val HIGHEST: Int = 30
    }
}
