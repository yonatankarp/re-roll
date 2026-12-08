package com.yonatankarp.reroll.application.port.input.shown

/**
 * The clues the party found of one secret, the newest first, at least one. The [clues] are kept as they are now
 * whatever becomes of the list given.
 */
@ConsistentCopyVisibility
data class Lead private constructor(val clues: List<Clue>) {
    init {
        require(clues.isNotEmpty()) { "A lead is a clue found, at least" }
    }

    /**
     * A clue as the party read it when they found it ([text]), and the [step] of the run it was found at: the place of
     * the input that brought it about among the run's inputs, its start the first, at 0.
     */
    data class Clue(val text: String, val step: Int)

    companion object {
        operator fun invoke(clues: List<Clue>): Lead = Lead(clues.toList())
    }
}
