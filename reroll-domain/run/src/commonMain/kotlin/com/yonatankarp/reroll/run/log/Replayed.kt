package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.turn.Step

/** What came of playing a run again from its inputs: played to the end of them, or refused at an answer. */
sealed interface Replayed<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent> {
    /** Played again: where the run stands at the end, and the [log] of each input. Equal by value. */
    @ConsistentCopyVisibility
    data class Played<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>
    private constructor(
        val state: GameState<S, F, R, E>,
        val log: List<LogEntry<S, F, R, E, V>>,
    ) : Replayed<S, F, R, E, V> {
        companion object {
            /** The replay, with [log] kept as it is now whatever becomes of the list given. */
            operator fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> invoke(
                state: GameState<S, F, R, E>,
                log: List<LogEntry<S, F, R, E, V>>,
            ): Played<S, F, R, E, V> = Played(state, log.toList())
        }
    }

    /**
     * An answer among the inputs was refused, for [reason], as the run played again stood when it came: the rules
     * or the adventure changed under it, or the log it was saved with says what its seed never played to.
     */
    data class Refused(val reason: Step.Refused) : Replayed<Nothing, Nothing, Nothing, Nothing, Nothing>
}
