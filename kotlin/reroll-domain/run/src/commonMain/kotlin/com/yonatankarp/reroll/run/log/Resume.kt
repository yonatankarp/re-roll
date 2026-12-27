package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.run.start.playDice
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.run.state.GameState
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.pending

/**
 * The run [save] kept, taken up again where it stood, by folding its log: nothing is rolled again. Refused, for
 * everything found wrong, when the save was made under another rule system, when its log does not begin with the
 * run's start, and when it starts the run more than once; and, the log being sound, when it leaves the run where it
 * had not settled, with work still to do or a decision for an actor the player does not control, which the player
 * must never be handed. Refused too when the log's start stands at other dice than the seed the save names gives,
 * and when an answer names another decision than the one the run waited on. Seeing that the run has settled, and what
 * it waited on before each answer, asks the rule system only what it waits on. Refused as damaged, beside another
 * rule system, when the rules or the adventure as they are now cannot take up its log, a frame of the rule system's own
 * pushed where its rules say it cannot stand among them.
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
    > Game<S, C, N, F, E, P, V, R>.resume(save: Save<S, F, R, E, V>): Resumption<S, F, R, E> {
    val playing = system.definition.id
    val anotherSystem =
        if (save.header.system != playing) Resumption.Finding.AnotherSystem(save.header.system, playing) else null
    // A refusal by the rules or the adventure while the log is taken up, such as of a scene they do not have, says
    // the log holds what, as they are now, cannot have happened. Anything else they throw is a bug, and escapes.
    return try {
        resume(save, anotherSystem)
    } catch (_: Refusal) {
        Resumption.Refused(listOfNotNull(anotherSystem, Resumption.Finding.Damaged))
    }
}

private fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.resume(
    save: Save<S, F, R, E, V>,
    anotherSystem: Resumption.Finding.AnotherSystem?,
): Resumption<S, F, R, E> {
    val first = save.log.firstOrNull()
    val start = save.log.flatMap { it.events }.firstOrNull()?.started()
    val findings = listOfNotNull(
        anotherSystem,
        Resumption.Finding.NoRunStart
            .takeIf { start == null || first == null || !first.input.starts() || first.events.isEmpty() },
        Resumption.Finding.StartedTwice.takeIf {
            save.log.flatMap { it.events }.count { it.started() != null } > 1 || save.log.drop(1).any { it.input.starts() }
        },
        Resumption.Finding.AnotherSeed.takeIf { start != null && start.dice != save.header.seed.playDice },
    )
    if (start == null || findings.isNotEmpty()) return Resumption.Refused(findings)
    // Where the run stood before each entry, and at the end: the log folded once, from its start.
    val stood = save.log.runningFold(start) { before, entry -> entry.events.fold(before, ::takenUp) }
    if (!save.log.zip(stood).all { (entry, before) -> answers(entry, before) }) {
        return Resumption.Refused(listOf(Resumption.Finding.AnsweredUnasked))
    }
    val state = stood.last()
    return if (settled(state)) Resumption.Resumed(state) else Resumption.Refused(listOf(Resumption.Finding.Unsettled))
}

/**
 * Where the run stands once [happened] has, as its saved log is taken up: a frame of the rule system's own pushed where
 * it could not have been, by the system's rules where the run stood just before, is refused, and the save with it.
 */
private fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.takenUp(
    before: GameState<S, F, R, E>,
    happened: Happened<S, F, R, E, V>,
): GameState<S, F, R, E> {
    val pushed = when (happened) {
        is Happened.OfRun -> when (val event = happened.event) {
            is RunEvent.FramePushed -> when (val frame = event.frame) {
                is Stacked.System -> frame.frame
                is Stacked.Story, is Stacked.Waiting -> null
            }
            is RunEvent.RunStarted, is RunEvent.DiceRolled, RunEvent.FramePopped -> null
        }
        is Happened.OfStory, is Happened.OfSystem -> null
    }
    if (pushed != null && !system.stands(pushed, before.system)) throw Refusal("$pushed cannot stand where the run stood")
    return apply(before, happened)
}

/**
 * Whether this entry's input is the start, or answers the decision the run waited on [before] it: a log cut or
 * spliced in the middle of a piece of work can still look settled, and only this sees it. It asks the rules what the
 * run waited on, and rolls nothing.
 */
private fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.answers(entry: LogEntry<S, F, R, E, V>, before: GameState<S, F, R, E>): Boolean =
    when (val input = entry.input) {
        is Input.Start -> true
        is Input.Answer -> pending(before)?.id == input.decision
    }

/** The id of the decision waiting. */
private val Pending<*, *>.id: String
    get() = when (this) {
        is Pending.OfStory -> decision.id
        is Pending.OfSystem -> decision.id
    }

/**
 * Whether the run at [state] stands where settling would stop at once: its story has ended, or a decision for the
 * player waits. Seeing it asks the rules only what the run waits on, so no work runs, no policy answers and nothing
 * rolls. A run with nothing stacked and no scene yet stands between its opening and entering its first scene; one
 * with its first scene still to enter may already wait on the player, when the rule system asks first.
 */
private fun <
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    > Game<S, C, N, F, E, P, V, R>.settled(state: GameState<S, F, R, E>): Boolean = when {
    state.story.ended != null -> true
    state.stack.isEmpty() && state.story.scene == null -> false
    else -> when (val waiting = pending(state)) {
        null -> false
        // The story asks only the player.
        is Pending.OfStory -> true
        is Pending.OfSystem -> waiting.decision.actor == ActorId.PLAYER
    }
}

private fun Input.starts(): Boolean = when (this) {
    is Input.Start -> true
    is Input.Answer -> false
}
