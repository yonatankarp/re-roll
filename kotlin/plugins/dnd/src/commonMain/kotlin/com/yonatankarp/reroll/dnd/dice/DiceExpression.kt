package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Dice to roll and add up, as the rules write them: 2d6 is two six-sided dice. */
data class DiceExpression(val count: Int, val sides: Int) {
    init {
        require(count >= 1) { "Dice come at least one at a time, not $count" }
        require(sides >= 1) { "A die has at least one side, not $sides" }
    }

    /** The total of every die, rolled one after another. [times] multiplies the dice, not the total. */
    fun roll(dice: Dice, times: Int): Int {
        require(times >= 1) { "Dice are rolled at least once over, not $times times" }
        val rolled = count.toLong() * times
        require(rolled <= Int.MAX_VALUE) { "$rolled dice are too many to roll" }
        return (1..rolled.toInt()).sumOf { dice.roll(sides) }
    }

    companion object {
        private val PATTERN = Regex("([1-9][0-9]*)d([1-9][0-9]*)")

        fun parse(text: String): DiceExpression? {
            val (count, sides) = PATTERN.matchEntire(text)?.destructured ?: return null
            return DiceExpression(count.toIntOrNull() ?: return null, sides.toIntOrNull() ?: return null)
        }

        fun of(text: String): DiceExpression = requireNotNull(parse(text)) { "\"$text\" must look like 2d6" }
    }
}
