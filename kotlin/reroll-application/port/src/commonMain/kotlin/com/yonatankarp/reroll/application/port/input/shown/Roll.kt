package com.yonatankarp.reroll.application.port.input.shown

/**
 * One roll of the dice, as the journal lists it: who rolled, or for damage who took it ([actor]), what was rolled
 * ([label]), the die, what was added and what it had to reach ([math]), and how it came out ([outcome]).
 */
data class Roll(val actor: String, val label: String, val math: String, val outcome: Outcome) {
    /** How a roll came out. */
    enum class Outcome {
        /** It reached what it had to. */
        Success,

        /** It fell short of what it had to reach. */
        Failure,

        /** It had nothing to reach, such as damage. */
        None,
    }
}
