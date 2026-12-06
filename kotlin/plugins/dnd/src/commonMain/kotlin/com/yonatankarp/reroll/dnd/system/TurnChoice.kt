package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option

/** What a creature can do when its turn comes, and the option that picks it. */
sealed interface TurnChoice {
    val option: Option

    /** End the turn, doing nothing more. */
    data object Pass : TurnChoice {
        override val option = Option(Option.Id("pass"), "End your turn")
    }

    /** Roll a Death Saving Throw, all a dying creature does on its turn. */
    data object DeathSave : TurnChoice {
        override val option = Option(Option.Id("deathSave"), "Roll a death saving throw")
    }

    /** Move, with [feetLeft] of this turn's movement still to spend. */
    data class Move(val feetLeft: Int) : TurnChoice {
        override val option get() = Option(Option.Id("move"), "Move ($feetLeft ft left)")
    }
}
