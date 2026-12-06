package com.yonatankarp.reroll.kernel.dice

/** The only source of chance the domain may use. */
interface Dice {
    /** A whole number from 0 up to, but not including, [count]. */
    fun below(count: Int): Int

    /** A whole number from 1 to [sides]. */
    fun roll(sides: Int): Int = below(sides) + 1

    data class Roll(val below: Int, val value: Int)
}
