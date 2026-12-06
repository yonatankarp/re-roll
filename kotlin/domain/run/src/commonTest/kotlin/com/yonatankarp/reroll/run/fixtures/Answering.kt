package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.start.opening
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.Turn
import com.yonatankarp.reroll.run.turn.settle

/**
 * What the run that [turn] stopped settles to once the decision it stopped on is answered with [option]: the
 * decision's own frame is pushed, over a wait taken off first where the decision waited on the stack, and the run is
 * settled from there. The turn given holds only what settling recorded, not the answer.
 */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.answered(turn: Turn<S, F, R, E, V>, option: String): Turn<S, F, R, E, V> {
    val answer = Option.Id(option)
    val events: List<Happened<S, F, R, E, V>> = when (val pending = checkNotNull(turn.pending) { "Nothing to answer" }) {
        is Pending.OfStory -> listOf(pushed(Stacked.Story(pending.decision.answered(answer))))
        is Pending.OfSystem ->
            listOf(popped).filter { turn.state.stack.lastOrNull() == Stacked.Waiting(pending.decision) } +
                pushed(Stacked.System(pending.decision.answered(answer)))
    }
    return settle(events.fold(turn.state, ::apply), emptyList())
}

/** What answering [turn] with each of [options] in turn settles to, a turn for each. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.answering(turn: Turn<S, F, R, E, V>, vararg options: String): List<Turn<S, F, R, E, V>> =
    options.runningFold(turn) { last, option -> answered(last, option) }.drop(1)

/** A run of this game opened from [seed] with nothing chosen, and settled. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.started(seed: String): Turn<S, F, R, E, V> {
    val opened = opening(Seed(seed), emptyMap())
    return settle(opened.state, listOf(Happened.OfRun(opened)))
}
