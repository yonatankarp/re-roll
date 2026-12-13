package com.yonatankarp.reroll.application.port.input.shown

/**
 * One roll of the dice, as the journal lists it: who rolled, or for damage who took it ([actor]), what was rolled
 * ([label]), the die, what was added and what it had to reach ([math]), and how it came out ([outcome]); the die that
 * counted, to lead the row, when one did ([kept]); whether the [actor] is a foe of the party ([foe]); and the round of
 * the fight it was rolled in, none outside a fight ([round]).
 */
data class Roll(
    val actor: String,
    val label: String,
    val math: String,
    val outcome: Outcome,
    val kept: Kept? = null,
    val foe: Boolean = false,
    val round: Int? = null,
) {
    init {
        require(round == null || round >= 1) { "A fight's rounds count from 1, not $round" }
    }

    /** How a roll came out. */
    enum class Outcome {
        /** It reached what it had to. */
        Success,

        /** It fell short of what it had to reach. */
        Failure,

        /** An attack that struck what it was made at. */
        Hit,

        /** An attack that missed what it was made at. */
        Miss,

        /** It had nothing to reach, such as damage. */
        None,
    }

    /** The die that counted: one of [sides] sides, showing [face]. */
    data class Kept(val sides: Int, val face: Int) {
        init {
            require(sides >= 2) { "A die has 2 sides or more, not $sides" }
            require(face in 1..sides) { "A die of $sides sides cannot show $face" }
        }
    }
}
