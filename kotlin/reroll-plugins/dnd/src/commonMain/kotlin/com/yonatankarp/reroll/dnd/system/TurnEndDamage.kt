package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Damage an effect deals the creature it is on as that creature's turn ends, as Acid Arrow's acid.

/**
 * What the effects on [this] creature deal it as its turn ends, once for each source in the order they came; nothing
 * once it is dead.
 */
internal fun Actor.turnEndDamage(): List<DndFrame.TurnEndDamage> =
    if (isDead) {
        emptyList()
    } else {
        effects.filter { it.damageAtTurnEnd != null }.map { it.source }.distinct().map { DndFrame.TurnEndDamage(id, it) }
    }

/**
 * The damage the first effect from [frame]'s source on its creature deals it as its turn ends: the dice rolled and
 * dealt as any damage is, then every effect from that source on it ends. Nothing for a creature gone from the fight,
 * or no longer under such an effect.
 */
internal fun DndState.turnEndDamaged(frame: DndFrame.TurnEndDamage, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val target = actors[frame.actor] ?: return emptyList()
    val effect = target.effects.firstOrNull { it.source == frame.source && it.damageAtTurnEnd != null } ?: return emptyList()
    val damage = checkNotNull(effect.damageAtTurnEnd)
    val rolled = damage.dice.roll(dice, times = 1)
    return dealt(target.id, mapOf(damage.type to rolled), critical = false, rulebook, dice) +
        Occurrence.Own(DndEvent.EffectEnded(target.id, frame.source, null))
}

/** The damage this effect deals as its creature's turn ends; null for any other effect. */
private val ActiveEffect.damageAtTurnEnd: Modifier.DamageAtTurnEnd?
    get() = modifier?.dealtAtTurnEnd

/** This modifier when it deals damage as the turn ends; null for any other. */
private val Modifier.dealtAtTurnEnd: Modifier.DamageAtTurnEnd?
    get() = when (this) {
        is Modifier.DamageAtTurnEnd -> this
        is Modifier.Adds, is Modifier.ArmorClassBase, is Modifier.ArmorClassBonus, is Modifier.MaxHpBonus,
        Modifier.NoHealing, Modifier.OpenToTheNextAttack, Modifier.AdvantageOnChecks, Modifier.AdvantageOnItsNextAttack,
        Modifier.NoOpportunityAttacks, Modifier.DisadvantageOnItsNextAttack, Modifier.Slowed, Modifier.CannotMove, Modifier.Halted, is Modifier.Resists, is Modifier.Marked,
        is Modifier.DamageBonus, is Modifier.AdvantageOnChecksWith, is Modifier.AdvantageOnSavesWith, Modifier.NoSpells, is Modifier.AdvantageOnSpellAttacksOf, is Modifier.SpellSaveDcBonusFor,
        -> null
    }
