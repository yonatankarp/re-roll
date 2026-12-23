package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// What holds a creature until it saves or is shaken out of it, as Sleep does.

/**
 * The allies within 5 feet that this creature can shake out of what holds them, with its action: of its side, alive,
 * and held by an effect another creature can shake off.
 */
internal fun Actor.shakeable(state: DndState): List<TurnChoice.Shake> = state.actors.values
    .filter { it.id != id && it.side == side && !it.isDead && state.feetBetween(this, it) <= BESIDE }
    .filter { ally -> ally.effects.any { it.shaken } }
    .map { TurnChoice.Shake(it.id) }

/** Every effect on this creature that another creature can shake off, ended. */
internal fun Actor.shakenAwake(): List<Occurrence<DndEvent>> =
    effects.filter { it.shaken }.map { Occurrence.Own(DndEvent.EffectEnded(id, it.source, it.caster)) }

/**
 * [actor]'s saves at the end of its turn: one for each source and caster of the effects on it that it saves against
 * again, in the order they came. A success ends that source's effects on it. A failure leaves them; or, where the save
 * has a worse condition, ends them and leaves it that instead, kept up as before but with no more saves and no end but
 * the caster's Concentration, damage or a shake, or nothing where it is immune to the worse condition.
 */
internal fun DndState.savedAgain(actor: Actor, rulebook: Rulebook, dice: Dice): List<DndEvent> =
    actor.effects.filter { it.repeats != null }.distinctBy { it.source to it.caster }.flatMap { effect ->
        val repeated = checkNotNull(effect.repeats)
        val thrown = actor.rollSave(repeated.ability, repeated.dc, this, rulebook, dice)
        val ended = DndEvent.EffectEnded(actor.id, effect.source, effect.caster)
        val worse = repeated.worse?.takeUnless { actor.immuneTo(it, rulebook) }?.let { condition ->
            ActiveEffect(
                effect.source, effect.caster, ActiveEffect.What.Has(condition), effect.lasts,
                endsOnDamage = effect.endsOnDamage, shaken = effect.shaken,
            )
        }
        when {
            thrown.saved -> listOfNotNull(thrown.rolled, ended)
            repeated.worse != null -> listOfNotNull(thrown.rolled, ended, worse?.let { DndEvent.EffectAdded(actor.id, it) })
            else -> listOfNotNull(thrown.rolled)
        }
    }

/**
 * [actor]'s saves once damage has hurt it: one for each source and caster of the effects on it that damage gives it
 * again, in the order they came, each with Advantage; a success ends that source's effects on it. A creature the
 * damage killed makes none.
 */
internal fun DndState.savedOnDamage(actor: Actor, rulebook: Rulebook, dice: Dice): List<DndEvent> {
    if (actor.isDead) return emptyList()
    return actor.effects.filter { it.savesOnDamage }.distinctBy { it.source to it.caster }.flatMap { effect ->
        val repeated = checkNotNull(effect.repeats)
        val thrown = actor.rollSave(repeated.ability, repeated.dc, this, rulebook, dice, advantage = true)
        listOfNotNull(thrown.rolled, DndEvent.EffectEnded(actor.id, effect.source, effect.caster).takeIf { thrown.saved })
    }
}

private const val BESIDE = 5
