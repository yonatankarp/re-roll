package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.turn.Input

/**
 * One thing the player put into a run, its start or an answer, and every event it brought about, in the order they
 * happened. Two that say the same are equal.
 */
@ConsistentCopyVisibility
data class LogEntry<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>
private constructor(
    val input: Input,
    val events: List<Happened<S, F, R, E, V>>,
) {
    companion object {
        /** The entry, with [events] kept as they are now whatever becomes of the list given. */
        operator fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> invoke(
            input: Input,
            events: List<Happened<S, F, R, E, V>>,
        ): LogEntry<S, F, R, E, V> = LogEntry(input, events.toList())
    }
}
