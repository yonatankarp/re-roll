package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.system.runningOutAsTheTurnPasses
import com.yonatankarp.reroll.kernel.actor.ActorId

val ALLY = ActorId("ally")

/** An effect that gives [condition], from Hold Person cast by the foe unless the test says otherwise. */
fun conditionFrom(condition: Condition, source: String = "spell:hold-person", caster: ActorId = FOE) =
    ActiveEffect(
        ActiveEffect.Source.of(source),
        caster,
        ActiveEffect.What.Has(condition),
        ActiveEffect.Lasts.UntilEnded,
    )

/** Chill Touch's hold on healing, cast by the foe unless the test says otherwise. */
fun noHealingFrom(source: String = "spell:chill-touch", caster: ActorId = FOE) =
    ActiveEffect(
        ActiveEffect.Source.of(source),
        caster,
        ActiveEffect.What.Changes(Modifier.NoHealing),
        ActiveEffect.Lasts.UntilEnded,
    )

fun effectEnded(actor: ActorId, source: String, caster: ActorId? = null) =
    DndEvent.EffectEnded(actor, ActiveEffect.Source.of(source), caster)

/** The state after each of [events] in turn. */
fun DndState.after(vararg events: DndEvent): DndState = events.fold(this) { state, event -> state.apply(event) }

/** The state once the turn passes as the rules pass it: the turn passed, then what runs out with it. */
fun DndState.turnPassed(): DndState {
    val turned = apply(DndEvent.TurnAdvanced)
    return turned.after(*runningOutAsTheTurnPasses(checkNotNull(turned.combat)).toTypedArray())
}

fun DndState.effectsOf(actor: ActorId): List<ActiveEffect> = actors.getValue(actor).effects
