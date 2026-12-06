package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.kernel.actor.ActorId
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
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.Pending
import com.yonatankarp.reroll.run.turn.pending

/**
 * The run [save] kept, taken up again where it stood, by folding its log: nothing is rolled again. Refused, for
 * everything found wrong, when the save was made under another rule system, when its log does not begin with the
 * run's start, and when it starts the run more than once; and, the log being sound, when it leaves the run where it
 * had not settled, with work still to do or a decision for an actor the player does not control, which the player
 * must never be handed. Seeing that the run has settled asks the rule system only what it waits on. Refused as
 * damaged, beside another rule system, when the rules or the adventure as they are now cannot take up its log.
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
    // An argument the rules or the adventure refuse while the log is taken up, such as a scene they do not have,
    // says the log holds what, as they are now, cannot have happened.
    return try {
        resume(save, anotherSystem)
    } catch (_: IllegalArgumentException) {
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
    val state = fold(save.log)
    val first = save.log.firstOrNull()
    val findings = listOfNotNull(
        anotherSystem,
        Resumption.Finding.NoRunStart
            .takeIf { state == null || first == null || !first.input.starts() || first.events.isEmpty() },
        Resumption.Finding.StartedTwice.takeIf {
            save.log.flatMap { it.events }.count { it.started() != null } > 1 || save.log.drop(1).any { it.input.starts() }
        },
    )
    if (state == null || findings.isNotEmpty()) return Resumption.Refused(findings)
    return if (settled(state)) Resumption.Resumed(state) else Resumption.Refused(listOf(Resumption.Finding.Unsettled))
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
