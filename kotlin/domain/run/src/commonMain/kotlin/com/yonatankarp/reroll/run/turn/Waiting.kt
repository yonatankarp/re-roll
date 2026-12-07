package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.StoryDecision
import com.yonatankarp.reroll.story.frame.offer

/**
 * The decision the run at [state] waits on, read off the state alone, so a run brought back to it waits on the same:
 * none once its story has ended; the rule system's decision waiting on top; none under the system's own frame; with
 * the story's frame on top, or nothing, a decision the system asks for by its own rules; and with nothing on top,
 * what the scene offers, none while the run stands in no scene. A run that has not settled may wait on none.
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
    > Game<S, C, N, F, E, P, V, R>.pending(state: GameState<S, F, R, E>): Pending<F, R>? {
    if (state.story.ended != null) return null
    return when (val top = state.stack.lastOrNull()) {
        is Stacked.Waiting -> Pending.OfSystem(top.decision)
        is Stacked.System -> null
        is Stacked.Story -> system.nextDecision(state.system)?.let { Pending.OfSystem(it) }
        null -> system.nextDecision(state.system)?.let { Pending.OfSystem(it) } ?: state.story.scene?.let { offered(state) }
    }
}

/** What the scene the run at [state] stands in offers, asked with the run as it stands; nothing when it offers none. */
private fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.offered(state: GameState<S, F, R, E>): Pending<F, R>? {
    val rules = SystemRules(system, state.system, SeededDice(state.dice))
    return when (val offered = adventure.offer(state.story, rules)) {
        is StoryDecision.Asked -> Pending.OfStory(offered.decision)
        StoryDecision.Ending, StoryDecision.DeadEnd -> null
    }
}
