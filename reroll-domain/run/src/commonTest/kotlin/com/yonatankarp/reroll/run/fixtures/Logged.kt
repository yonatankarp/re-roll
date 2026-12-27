package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Replayed
import com.yonatankarp.reroll.run.log.Resumption
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Step
import com.yonatankarp.reroll.run.turn.Turn
import com.yonatankarp.reroll.run.turn.step

/** The start of a run with nothing chosen. */
internal val NOTHING_CHOSEN = Input.Start(emptyMap())

/** Every turn a run of this game started from [seed] settled to: the start's, then one for each of [options] in turn. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.turnsOf(seed: String, vararg options: String): List<Turn<S, F, R, E, V>> =
    started(seed).let { listOf(it) + answering(it, *options) }

/**
 * The log of a run of this game started from [seed] with nothing chosen and answered with each of [options] in turn:
 * the start with what it brought about, then each answer to the decision the turn before stopped on, with its own.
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
    > Game<S, C, N, F, E, P, V, R>.logOf(seed: String, vararg options: String): List<LogEntry<S, F, R, E, V>> {
    val turns = turnsOf(seed, *options)
    return listOf(LogEntry(NOTHING_CHOSEN, turns.first().events)) +
        options.indices.map { LogEntry(answerTo(turns[it], options[it]), turns[it + 1].events) }
}

/** The d6 system's id. */
internal val D6 = PluginId.of("d6")

/** The haunted house's id, which a save names unless told otherwise; taking a save up again reads no adventure. */
internal val THE_HOUSE = PluginId.of("haunted-house")

/** A save of [log], made under [system], of [adventure] started from [seed]. */
internal fun <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> aSaveOf(
    log: List<LogEntry<S, F, R, E, V>>,
    system: PluginId = D6,
    adventure: PluginId = THE_HOUSE,
    seed: Seed = Seed("hallway"),
) = Save(Save.Header(system, adventure, seed), log)

/** Where a run taken up again stands, or none when it was refused. */
internal val <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect> Resumption<S, F, R, E>.taken:
    GameState<S, F, R, E>?
    get() = when (this) {
        is Resumption.Resumed -> state
        is Resumption.Refused -> null
    }

/** What each of [answers] brought about, played in turn from [state], with where the run stood after it. */
internal fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.playedOn(
    state: GameState<S, F, R, E>,
    answers: List<Input.Answer>,
): List<Pair<List<Happened<S, F, R, E, V>>, GameState<S, F, R, E>>> {
    var now = state
    return answers.map { answer ->
        when (val step = step(now, answer)) {
            is Step.Taken -> (step.turn.events to step.turn.state).also { now = step.turn.state }
            is Step.Refused -> error("The answer $answer was refused: $step")
        }
    }
}

/** The run played again to the end of its inputs, or none when an answer among them was refused. */
internal val <S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> Replayed<S, F, R, E, V>.played:
    Replayed.Played<S, F, R, E, V>?
    get() = when (this) {
        is Replayed.Played -> this
        is Replayed.Refused -> null
    }
