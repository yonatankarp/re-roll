package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * Dice that answer with [values] in turn, whatever they are asked, and remember each count they were asked to roll
 * below. With no value left they refuse, so dice loaded with nothing show that nothing was rolled.
 */
internal class LoadedDice(vararg values: Int) : Dice {
    private val left = values.toMutableList()
    private val counts = mutableListOf<Int>()
    val asked: List<Int> get() = counts

    override fun below(count: Int): Int {
        counts += count
        check(left.isNotEmpty()) { "The dice were rolled below $count with nothing loaded" }
        return left.removeFirst()
    }
}
