package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent

/**
 * Where the run whose [log] this is stands: every event of every entry folded in order, from the run's start, which
 * must come first. Nothing is rolled or decided again, so the rule system is asked only to fold its own events. None
 * when the log does not begin with the run's start.
 */
fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.fold(log: List<LogEntry<S, F, R, E, V>>): GameState<S, F, R, E>? {
    val events = log.flatMap { it.events }
    val start = events.firstOrNull()?.started() ?: return null
    return events.fold(start, ::apply)
}

/** Where the run began, when this is its start. */
internal fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect> Happened<S, F, R, E, *>.started():
    GameState<S, F, R, E>? = when (this) {
    is Happened.OfRun -> when (val event = event) {
        is RunEvent.RunStarted -> event.state
        is RunEvent.DiceRolled, is RunEvent.FramePushed, RunEvent.FramePopped -> null
    }
    is Happened.OfStory, is Happened.OfSystem -> null
}
