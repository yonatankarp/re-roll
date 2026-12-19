package com.yonatankarp.reroll.application.port.input.shown

/**
 * One roll of the dice, as the journal lists it: who rolled, or for damage who took it ([actor]), what was rolled
 * ([label]), the die, what was added and what it had to reach ([math]), and how it came out ([outcome]); the die that
 * counted, to lead the row, when one did ([kept]); whether the [actor] is a foe of the party ([foe]); and the round of
 * the fight it was rolled in, none outside a fight ([round]); whether the player's own hero rolled it ([mine]), and the
 * die rolled beside the one that counted and set aside, as with Advantage or Disadvantage ([setAside]), none where one
 * die was rolled. A die is set aside only beside one that counted, of the same sides.
 */
data class Roll(
    val actor: String,
    val label: String,
    val math: String,
    val outcome: Outcome,
    val kept: Kept? = null,
    val foe: Boolean = false,
    val round: Int? = null,
    val mine: Boolean = false,
    val setAside: Kept? = null,
) {
    init {
        require(round == null || round >= 1) { "A fight's rounds count from 1, not $round" }
        require(setAside == null || setAside.sides == kept?.sides) { "A die set aside lies beside one that counted, of its sides, not beside $kept" }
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
