package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Keeping up an effect turn by turn, as a Rage: it lasts until the end of its caster's next turn, and on that turn an
// attack roll against a foe, a save forced on one, or a Bonus Action spent on it extends it to the end of the next.

/**
 * What [actor] making an attack roll against [foe], or forcing a save on it, extends: each source of the effects it
 * keeps up on itself that would end as this turn ends, when [foe] is on another side; nothing otherwise.
 */
internal fun DndState.extendedBy(actor: ActorId, foe: ActorId): List<DndEvent> {
    val forcing = actors[actor] ?: return emptyList()
    if (actors[foe]?.side == forcing.side) return emptyList()
    return forcing.endingThisTurn().map { DndEvent.EffectExtended(actor, it) }
}

/**
 * The sources of the effects [this] creature keeps up on itself, turn by turn, that end as its turn ends unless it
 * extends them, in the order it came under them.
 */
internal fun Actor.endingThisTurn(): List<ActiveEffect.Source> = effects
    .filter { it.extendable && it.caster == id && it.lasts == ActiveEffect.Lasts.UntilCastersTurnEnds }
    .map { it.source }.distinct()

/**
 * The effects kept up turn by turn that end as the fight is looked at: each whose caster is down or Incapacitated, or
 * wears Heavy armour, as a Rage ends early when its barbarian dons it, on each creature in the order.
 */
internal fun DndState.droppedUnkept(rulebook: Rulebook): List<DndEvent> = combat?.order.orEmpty().mapNotNull(actors::get)
    .flatMap { holder ->
        holder.effects.filter { it.extendable }.map { it.source to it.caster }.distinct().filter { (_, caster) ->
            val keeping = actors[caster]
            keeping == null || keeping.isDown || keeping.isIncapacitated || keeping.wearsHeavyArmour(rulebook)
        }.map { (source, caster) -> DndEvent.EffectEnded(holder.id, source, caster) }
    }

/** Whether [this] creature wears Heavy armour, in which it can neither enter a Rage nor keep one up. */
internal fun Actor.wearsHeavyArmour(rulebook: Rulebook): Boolean = armourWorn(rulebook).any { it.type == Armor.Type.Heavy }

/**
 * What [this] creature may extend with its Bonus Action: with that left, each way of using its features whose effects it
 * keeps up turn by turn would end as this turn ends.
 */
internal fun Actor.extensions(): List<TurnChoice.Extend> {
    if (!budget.bonusAction) return emptyList()
    val ending = endingThisTurn()
    return build?.features.orEmpty().flatMap { feature ->
        feature.activations.indices.filter { featureSource(feature.id, it) in ending }
            .map { TurnChoice.Extend(id, feature.id, it, feature.name) }
    }
}

/** [extending] taken: what the feature left extended to the end of the user's next turn. */
internal fun extended(extending: TurnChoice.Extend): List<Occurrence<DndEvent>> =
    listOf(Occurrence.Own(DndEvent.EffectExtended(extending.user, featureSource(extending.feature, extending.activation))))
