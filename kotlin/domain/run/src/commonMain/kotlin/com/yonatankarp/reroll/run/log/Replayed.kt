package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.GameState

/** A run played again from its inputs: where it stands at the end, and the [log] of each input. Equal by value. */
@ConsistentCopyVisibility
data class Replayed<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>
private constructor(
    val state: GameState<S, F, R, E>,
    val log: List<LogEntry<S, F, R, E, V>>,
) {
    companion object {
        /** The replay, with [log] kept as it is now whatever becomes of the list given. */
        operator fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> invoke(
            state: GameState<S, F, R, E>,
            log: List<LogEntry<S, F, R, E, V>>,
        ): Replayed<S, F, R, E, V> = Replayed(state, log.toList())
    }
}
