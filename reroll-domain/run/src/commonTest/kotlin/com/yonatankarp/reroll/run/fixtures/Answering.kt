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
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.Turn
import com.yonatankarp.reroll.run.turn.start
import com.yonatankarp.reroll.run.turn.step

/** The id of the decision a run stopped on. */
internal val Pending<*, *>.decisionId: String
    get() = when (this) {
        is Pending.OfStory -> decision.id
        is Pending.OfSystem -> decision.id
    }

/** [option] as the answer to the decision the run that [turn] stopped on waits on. */
internal fun answerTo(turn: Turn<*, *, *, *, *>, option: String) =
    Input.Answer(checkNotNull(turn.pending) { "Nothing to answer" }.decisionId, Option.Id(option))

/** What the run that [turn] stopped settles to once the decision it stopped on is answered with [option]. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.answered(turn: Turn<S, F, R, E, V>, option: String): Turn<S, F, R, E, V> =
    when (val step = step(turn.state, answerTo(turn, option))) {
        is Step.Taken -> step.turn
        is Step.Refused -> error("The answer $option was refused: $step")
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
    > Game<S, C, N, F, E, P, V, R>.answering(
    turn: Turn<S, F, R, E, V>,
    vararg options: String,
): List<Turn<S, F, R, E, V>> =
    options.runningFold(turn) { last, option -> answered(last, option) }.drop(1)

/** A run of this game started from [seed] with nothing chosen. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.started(seed: String): Turn<S, F, R, E, V> =
    start(Seed(seed), Input.Start(emptyMap()))
