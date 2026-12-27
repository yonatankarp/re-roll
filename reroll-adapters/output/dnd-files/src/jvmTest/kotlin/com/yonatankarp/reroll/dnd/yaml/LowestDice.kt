package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.dice.Dice

/** Dice that always show 1, and keep the sides of each die rolled, in order. */
class LowestDice : Dice {
    private val rolled = mutableListOf<Int>()

    /** The sides of each die rolled so far. */
    val sides: List<Int> get() = rolled.toList()

    override fun below(count: Int): Int = 0.also { rolled += count }
}
