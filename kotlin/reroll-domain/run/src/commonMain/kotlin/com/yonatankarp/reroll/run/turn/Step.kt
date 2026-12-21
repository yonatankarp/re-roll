package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState

/** What an answer did to a run: carried it on to where it next stops, or was refused and changed nothing. */
sealed interface Step<
    out S : SystemState,
    out F : SystemFrame,
    out R : Resume<F>,
    out E : SystemEffect,
    out V : SystemEvent,
    > {
    /** The answer was taken, and the run settled to [turn], whose events begin with the answer's own. */
    class Taken<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>(
        val turn: Turn<S, F, R, E, V>,
    ) : Step<S, F, R, E, V>

    /** Why an answer was refused. Two refusals for the same reason are equal. */
    sealed interface Refused : Step<Nothing, Nothing, Nothing, Nothing, Nothing> {
        /** The refusal in the words a player is told. */
        val said: String

        /** The run waits on no decision: its story has ended, or it has not settled. */
        data object NothingWaiting : Refused {
            override val said: String get() = "No decision is waiting"
        }

        /** The run waits on the decision [waiting], and the answer was to [answered], another. */
        data class AnotherWaiting(val waiting: String, val answered: String) : Refused {
            init {
                require(waiting.isNotBlank()) { "Another decision waits only where one does" }
                require(answered.isNotBlank()) { "An answer to another decision names the one it answers" }
                require(waiting != answered) { "An answer to the decision waiting is not to another" }
            }

            override val said: String get() = "Expected an answer to $waiting, not $answered"
        }

        /** The decision waiting does not offer [option]. */
        data class NotOffered(val option: Option.Id) : Refused {
            override val said: String get() = "Unknown option \"$option\""
        }

        /**
         * The rule system cannot play the answer from where the run stands, as told by [said]: what the run holds was
         * damaged before it was taken up, since the rules play every answer they offer.
         */
        data class Unplayable(override val said: String) : Refused
    }
}
