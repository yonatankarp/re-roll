package com.yonatankarp.reroll.dnd.difficulty

import kotlin.jvm.JvmInline
import kotlin.math.floor

/** The share of the damage that hurts a party member it takes: above 0, as a fraction of the whole. */
@JvmInline
value class PartyShare private constructor(val fraction: Double) {
    /**
     * What [amount] damage comes to: the share of it, rounded to the nearest with a half going up, and never less
     * than 1. No damage, or less, is left as it is.
     */
    fun of(amount: Int): Int {
        if (amount <= 0) return amount
        return maxOf(1, floor(amount * fraction + HALF).toInt())
    }

    companion object {
        private const val HALF = 0.5

        fun parse(fraction: Double): PartyShare? = if (fraction > 0.0 && fraction.isFinite()) PartyShare(fraction) else null

        fun of(fraction: Double): PartyShare =
            requireNotNull(parse(fraction)) { "A share of damage is above 0, not $fraction" }
    }
}
