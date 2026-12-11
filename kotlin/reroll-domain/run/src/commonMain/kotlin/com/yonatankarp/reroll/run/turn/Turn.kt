package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened

/**
 * Where a run stands once it has settled: its [state], every event that brought it there in the order it happened,
 * and the decision it has stopped on, which is none once the story has ended or where it stopped at a roll it was only
 * tried as far as.
 */
class Turn<out S : SystemState, out F : SystemFrame, out R : Resume<F>, out E : SystemEffect, out V : SystemEvent>
internal constructor(
    val state: GameState<S, F, R, E>,
    events: List<Happened<S, F, R, E, V>>,
    val pending: Pending<F, R>?,
) {
    val events: List<Happened<S, F, R, E, V>> = events.toList()
}
