package com.yonatankarp.reroll.application.port.input.shown

/**
 * One roll of the dice, as the journal lists it: who rolled, or for damage who took it ([actor]), what was rolled
 * ([label]), the die, what was added and what it had to reach ([math]), and how it came out ([outcome]); the die that
 * counted, to lead the row, when one did ([kept]); whether the [actor] is a foe of the party ([foe]); and the round of
 * the fight it was rolled in, none outside a fight ([round]); whether the player's own hero rolled it ([mine]), and the
 * die rolled beside the one that counted and set aside, as with Advantage or Disadvantage ([setAside]), none where one
 * die was rolled. A die is set aside only beside one that counted, of the same sides. What was added to the die that
 * counted ([bonus]), none where the roll tells none, and so what it came to ([total]); and, for a die thrown on the
 * table, how it came out for the party ([verdict]) and what the DM says of it, one sentence ([said]), none where the
 * rule system says nothing.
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
    val bonus: Int? = null,
    val verdict: Verdict = Verdict.Told,
    val said: String? = null,
) {
    init {
        require(bonus == null || kept != null) { "Only a die that counted has a bonus added to it" }
        require(round == null || round >= 1) { "A fight's rounds count from 1, not $round" }
        require(setAside == null || setAside.sides == kept?.sides) { "A die set aside lies beside one that counted, of its sides, not beside $kept" }
    }

    /** What the die that counted came to with its [bonus] added, none where no bonus is told. */
    val total: Int? get() = bonus?.let { added -> kept?.let { it.face + added } }

    /** How a roll came out for the party, as the table colours and marks it. */
    enum class Verdict {
        /** It went the party's way: a hit, a check or a save made. */
        Gained,

        /** A Critical Hit by one of the party. */
        Perfect,

        /** It went nowhere: a miss, a check or a save failed. */
        Lost,

        /** A foe's attack struck one of the party. */
        Harm,

        /** It had nothing to reach, such as a Hit Die. */
        Told,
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
