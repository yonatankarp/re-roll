package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Decision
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
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.Stacked

/**
 * The rule system's own answer to its [decision] for an actor the player does not control, given with the run at
 * [state] and the piece's [dice], as a piece of work records it: the play dice when they rolled, the decision taken
 * off where it waited on top, then the decision's frame for the answer. None for the player's own decision, which
 * the run stops on. An answer that is none of the decision's options means the system is broken, and stops the run.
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
    > Game<S, C, N, F, E, P, V, R>.byPolicy(
    decision: Decision<F, R>,
    state: GameState<S, F, R, E>,
    dice: SeededDice,
): List<Happened<S, F, R, E, V>>? {
    if (decision.actor == ActorId.PLAYER) return null
    val answer = system.decidePolicy(decision, state.system, dice)
    check(decision.accepts(answer)) { "Policy chose unknown option \"$answer\" for ${decision.id}" }
    return listOfNotNull(dice.takeIf { it.rolls.isNotEmpty() }?.let(::rolled)) +
        takenOff(state) +
        pushed(Stacked.System(decision.answered(answer)))
}
