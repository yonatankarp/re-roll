package com.yonatankarp.reroll.fixtures.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Dice that always give [roll], and record each count they are asked to roll below. */
class Rolls(private val roll: Int) : Dice {
    val asked = mutableListOf<Int>()

    override fun below(count: Int): Int = roll.also { asked += count }
}
