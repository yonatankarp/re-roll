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
import com.yonatankarp.reroll.run.turn.Input
import com.yonatankarp.reroll.run.turn.settle

/**
 * The run [save] kept, taken up again where it stood, by folding its log: nothing is rolled again. Refused, for
 * everything found wrong, when the save was made under another rule system, when its log does not begin with the
 * run's start, and when it starts the run more than once; and, the log being sound, when it leaves the run where it
 * had not settled, with work still to do or a decision for an actor the player does not control, which the player
 * must never be handed. Seeing that the run has settled asks the rule system what it waits on, as settling does.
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
    val state = fold(save.log)
    val first = save.log.firstOrNull()
    val findings = listOfNotNull(
        if (save.header.system != playing) Resumption.Finding.AnotherSystem(save.header.system, playing) else null,
        Resumption.Finding.NoRunStart
            .takeIf { state == null || first == null || !first.input.starts() || first.events.isEmpty() },
        Resumption.Finding.StartedTwice.takeIf {
            save.log.flatMap { it.events }.count { it.started() != null } > 1 || save.log.drop(1).any { it.input.starts() }
        },
    )
    if (state == null || findings.isNotEmpty()) return Resumption.Refused(findings)
    // A run is saved where it settled: settling it again does nothing, and rolls nothing.
    return if (settle(state, emptyList()).events.isEmpty()) {
        Resumption.Resumed(state)
    } else {
        Resumption.Refused(listOf(Resumption.Finding.Unsettled))
    }
}

private fun Input.starts(): Boolean = when (this) {
    is Input.Start -> true
    is Input.Answer -> false
}
