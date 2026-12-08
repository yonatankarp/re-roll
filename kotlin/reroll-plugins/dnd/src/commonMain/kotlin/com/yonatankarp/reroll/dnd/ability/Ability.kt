package com.yonatankarp.reroll.dnd.ability

import kotlin.jvm.JvmInline

/** The six abilities, in the order the rules list them. */
enum class Ability {
    Strength,
    Dexterity,
    Constitution,
    Intelligence,
    Wisdom,
    Charisma,
    ;

    /** How strong a creature is in one ability: 1 to 30. */
    @JvmInline
    value class Score private constructor(val value: Int) {
        /** What the score adds to a roll: one for every two points above 10, rounded down. */
        val modifier: Int get() = (value - 10).floorDiv(2)

        companion object {
            fun parse(value: Int): Score? = if (value in 1..30) Score(value) else null

            fun of(value: Int): Score = requireNotNull(parse(value)) { "An ability score is 1 to 30, not $value" }
        }
    }
}
