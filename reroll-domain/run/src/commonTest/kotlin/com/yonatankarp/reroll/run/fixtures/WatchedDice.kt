package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.dice.Dice

/** The [dice] a rule system is handed, remembering each roll made on them through here, in order. */
internal class WatchedDice(private val dice: Dice) : Dice {
    private val made = mutableListOf<Dice.Roll>()
    val rolls: List<Dice.Roll> get() = made.toList()

    override fun below(count: Int): Int = dice.below(count).also { made += Dice.Roll(count, it) }
}
