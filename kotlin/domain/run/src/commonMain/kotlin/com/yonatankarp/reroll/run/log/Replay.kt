package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.start
import com.yonatankarp.reroll.run.turn.step

/**
 * The run started from [seed] played again from [inputs]: the start first, then each answer in turn, each logged with
 * what it brought about. Played again, a run rolls again, so the same seed and inputs give the same run only while
 * the rules stay the same. Inputs that could not have been played are a mistake of whoever gives them: a replay that
 * does not begin with one start, a second start, or an answer the run refuses, which is named as it was refused.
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
    > Game<S, C, N, F, E, P, V, R>.replay(seed: Seed, inputs: List<Input>): Replayed<S, F, R, E, V> {
    val first = when (val input = inputs.firstOrNull()) {
        is Input.Start -> input
        is Input.Answer, null -> throw IllegalArgumentException("A replay must begin with start")
    }
    var turn = start(seed, first)
    val log = mutableListOf(LogEntry(first, turn.events))
    for (input in inputs.drop(1)) {
        val answer = when (input) {
            is Input.Answer -> input
            is Input.Start -> throw IllegalArgumentException("A run can only start once")
        }
        turn = when (val step = step(turn.state, answer)) {
            is Step.Taken -> step.turn
            is Step.Refused -> throw IllegalArgumentException(step.said())
        }
        log += LogEntry(answer, turn.events)
    }
    return Replayed(turn.state, log)
}

// A refusal as a player is told it.
private fun Step.Refused.said(): String = when (this) {
    Step.Refused.NothingWaiting -> "No decision is waiting"
    is Step.Refused.AnotherWaiting -> "Expected an answer to $waiting, not $answered"
    is Step.Refused.NotOffered -> "Unknown option \"$option\""
}
