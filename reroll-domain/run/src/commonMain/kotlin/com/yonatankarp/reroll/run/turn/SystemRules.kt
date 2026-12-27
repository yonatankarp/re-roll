package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.story.scene.Rules

/**
 * The rule [system] as a story asks it, for one piece of a run's work: each question is answered by the run's
 * [state] as it stands before that piece, and what the system rolls for an effect or an encounter it rolls on the
 * piece's [dice]. What the system makes of anything is its whole result, kept for the run to record.
 */
internal class SystemRules<
    S : SystemState,
    C : Check,
    N : Encounter,
    F : SystemFrame,
    E : SystemEffect,
    P : SystemPredicate,
    V : SystemEvent,
    R : Resume<F>,
    >(
    private val system: GameSystem<S, C, N, F, E, P, V, R>,
    private val state: S,
    private val dice: Dice,
) : Rules<E, P, C, N, SystemResult<V, F, R>> {
    override fun holds(predicate: P): Boolean = system.holds(predicate, state)

    override fun apply(effect: E): SystemResult<V, F, R> = system.applyEffect(effect, state, dice)

    // The check is rolled on the dice the story hands on, which are the piece's own.
    override fun resolve(check: C, dice: Dice): Rules.Resolved<SystemResult<V, F, R>> {
        val resolved = system.resolveCheck(check, state, dice)
        return Rules.Resolved(resolved.outcome, SystemResult(resolved.events, resolved.next))
    }

    override fun start(encounter: N, options: Encounter.Options): SystemResult<V, F, R> =
        system.startEncounter(encounter, options, state, dice)

    override fun rests(): List<RestOption<E>> = system.rests(state)

    override fun sceneActions(): List<SceneAction<E>> = system.sceneActions(state)

    // What passing into another scene does gives only events of the system's own.
    override fun entered(): SystemResult<V, F, R> = SystemResult(system.sceneEntered(state).map { Occurrence.Own(it) })
}
