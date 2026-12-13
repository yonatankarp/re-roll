package com.yonatankarp.reroll.application.port.input.shown

import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A moment of a fight the board plays out as it happened, in the order it happened: a roll, a blow landing, a condition
 * gained. It changes nothing of the run; it is only how what happened is shown.
 */
sealed interface Cue {
    /** The die [roll] the fighter [by] rolled, at the fighter [at], none where it was rolled at no one, such as a save. */
    data class Rolled(val by: ActorId, val at: ActorId?, val roll: Roll) : Cue

    /** The [fighter] took [amount] damage, in the system's words ([said]). */
    data class Hurt(val fighter: ActorId, val amount: Int, val said: String) : Cue {
        init {
            require(amount >= 0) { "Damage is taken in 0 points or more, not $amount" }
        }
    }

    /** The [fighter] came under a [condition], such as "Prone", in the system's words ([said]). */
    data class Gained(val fighter: ActorId, val condition: String, val said: String) : Cue
}
