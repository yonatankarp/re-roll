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
 * has a worse condition, ends them and leaves it that instead, with no more saves: a spell's kept up as before with no
 * end but the caster's Concentration, damage or a shake, a stat block's for as long as it prints
 * ([DndState.worseOfAStatBlock]); or nothing where it is immune to the worse condition.
 *
 * shortcut: a second failure against a worse condition it is immune to ends the first one too (weaker), upgrade when a
 * save made again tells its failures apart from its end.
 */
internal fun DndState.savedAgain(actor: Actor, rulebook: Rulebook, dice: Dice): List<DndEvent> =
    actor.effects.filter { it.repeats != null }.distinctBy { it.source to it.caster }.fold(emptyList()) { events, effect ->
        // Each save is made as the ones before it left the creature, so a use of Legendary Resistance is spent once.
        val now = afterOwn(events.map { Occurrence.Own(it) })
        val saving = now.actors.getValue(actor.id)
        val repeated = checkNotNull(effect.repeats)
        val ended = DndEvent.EffectEnded(actor.id, effect.source, effect.caster)
        val worse = repeated.worse?.takeUnless { saving.immuneTo(it, rulebook) }?.let { condition ->
            if (effect.source.printedPlace != null) {
                now.worseOfAStatBlock(effect, condition, actor.id, rulebook)
            } else {
                ActiveEffect(
                    effect.source, effect.caster, ActiveEffect.What.Has(condition), effect.lasts,
                    endsOnDamage = effect.endsOnDamage, shaken = effect.shaken,
                )
            }
        }
        // A failure that ends the effect for a worse condition it is immune to leaves it as a success would.
        val stakes = if (repeated.worse != null && worse == null) Stakes.Harmless else Stakes.Lasting
        val thrown = saving.rollSave(repeated.ability, repeated.dc, now, rulebook, dice, stakes = stakes, againstSpell = effect.source.ofASpell)
        events + when {
            thrown.saved -> thrown.events + ended
            repeated.worse != null -> thrown.events + listOfNotNull(ended, worse?.let { DndEvent.EffectAdded(actor.id, it) })
            else -> thrown.events
        }
    }

/**
 * [actor]'s saves once damage has hurt it: one for each source and caster of the effects on it that damage gives it
 * again, in the order they came, each with Advantage; a success ends that source's effects on it. A creature the
 * damage killed makes none.
 */
internal fun DndState.savedOnDamage(actor: Actor, rulebook: Rulebook, dice: Dice): List<DndEvent> {
    if (actor.isDead) return emptyList()
    return actor.effects.filter { it.savesOnDamage }.distinctBy { it.source to it.caster }.fold(emptyList()) { events, effect ->
        // Each save is made as the ones before it left the creature, so a use of Legendary Resistance is spent once.
        val now = afterOwn(events.map { Occurrence.Own(it) })
        val repeated = checkNotNull(effect.repeats)
        val thrown = now.actors.getValue(actor.id).rollSave(repeated.ability, repeated.dc, now, rulebook, dice, advantage = true)
        events + thrown.events + listOfNotNull(DndEvent.EffectEnded(actor.id, effect.source, effect.caster).takeIf { thrown.saved })
    }
}

private const val BESIDE = 5
