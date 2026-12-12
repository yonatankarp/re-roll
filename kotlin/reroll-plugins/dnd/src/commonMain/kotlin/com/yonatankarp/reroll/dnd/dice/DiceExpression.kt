package com.yonatankarp.reroll.dnd.dice

import com.yonatankarp.reroll.kernel.dice.Dice

/** Dice to roll and add up, as the rules write them: 2d6 is two six-sided dice. */
data class DiceExpression(val count: Int, val die: Die) {
    init {
        require(count >= 1) { "Dice come at least one at a time, not $count" }
    }

    /** The total of every die, rolled one after another. [times] multiplies the dice, not the total. */
    fun roll(dice: Dice, times: Int): Int {
        require(times >= 1) { "Dice are rolled at least once over, not $times times" }
        val rolled = count.toLong() * times
        require(rolled <= Int.MAX_VALUE) { "$rolled dice are too many to roll" }
        return (1..rolled.toInt()).sumOf { dice.roll(die.sides) }
    }

    /** What the higher of two rolls of these dice comes to on average. */
    val higherOfTwoAverage: Double
        get() {
            val chances = (1..count).fold(listOf(1.0)) { totals, _ ->
                List(totals.size + die.sides - 1) { total ->
                    (1..die.sides).sumOf { face -> totals.getOrNull(total - face + 1) ?: 0.0 } / die.sides
                }
            }
            var below = 0.0
            return chances.withIndex().sumOf { (index, chance) ->
                val atMost = below + chance
                ((index + count) * (atMost * atMost - below * below)).also { below = atMost }
            }
        }

    companion object {
        private val PATTERN = Regex("([1-9][0-9]*)d([1-9][0-9]*)")

        /** Null for text that is not dice, and for a die the rules do not roll (1d7). */
        fun parse(text: String): DiceExpression? {
            val (count, sides) = PATTERN.matchEntire(text)?.destructured ?: return null
            val die = Die.entries.find { it.sides == sides.toIntOrNull() } ?: return null
            return DiceExpression(count.toIntOrNull() ?: return null, die)
        }

        fun of(text: String): DiceExpression =
            requireNotNull(parse(text)) { "\"$text\" must look like 2d6, with a die the rules roll" }
    }
}
