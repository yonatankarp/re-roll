package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.system.ActorId

val ALLY = ActorId("ally")

/** An effect that gives [condition], from Hold Person cast by the foe unless the test says otherwise. */
fun conditionFrom(condition: Condition, source: String = "spell:hold-person", caster: ActorId = FOE) =
    ActiveEffect(ActiveEffect.Source.of(source), caster, ActiveEffect.What.Has(condition))

/** Chill Touch's hold on healing, cast by the foe unless the test says otherwise. */
fun noHealingFrom(source: String = "spell:chill-touch", caster: ActorId = FOE) =
    ActiveEffect(ActiveEffect.Source.of(source), caster, ActiveEffect.What.Changes(Modifier.NoHealing))

fun effectEnded(actor: ActorId, source: String, caster: ActorId? = null) =
    DndEvent.EffectEnded(actor, ActiveEffect.Source.of(source), caster)

/** The state after each of [events] in turn, starting from [actors]. */
fun DndState.after(vararg events: DndEvent): DndState = events.fold(this) { state, event -> state.apply(event) }

fun DndState.effectsOf(actor: ActorId): List<ActiveEffect> = actors.getValue(actor).effects
