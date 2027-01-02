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
 * What the effects on [this] creature deal it as its turn in [round] ends, once for each source in the order they came;
 * nothing once it is dead.
 *
 * shortcut: of two creatures' damage printed at the same place of their stat blocks one is dealt (weaker where they are
 * different actions), and damage whose turn is passed over, or whose fight ends first, is never dealt (weaker), upgrade
 * when this damage's frame names who left it, and when time passes outside a fight turn by turn.
 */
internal fun Actor.turnEndDamage(round: Int): List<DndFrame.TurnEndDamage> =
    if (isDead) {
        emptyList()
    } else {
        effects.filter { it.damageAtTurnEnd != null && it.isDue(round) }.map { it.source }.distinct().map { DndFrame.TurnEndDamage(id, it) }
    }

/**
 * The damage the first effect from [frame]'s source on its creature deals it as its turn ends: the dice rolled and
 * dealt as any damage is, then that effect ends, where it waited for this turn's end, or else every effect from that
 * source on it. Nothing for a creature gone from the fight, or no longer under such an effect.
 */
internal fun DndState.turnEndDamaged(frame: DndFrame.TurnEndDamage, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val target = actors[frame.actor] ?: return emptyList()
    val round = combat?.round ?: return emptyList()
    val effect = target.effects.firstOrNull { it.source == frame.source && it.damageAtTurnEnd != null && it.isDue(round) } ?: return emptyList()
    val damage = checkNotNull(effect.damageAtTurnEnd)
    val rolled = damage.dice.roll(dice, times = 1)
    val ended = if (effect.runsOut != null) DndEvent.EffectRanOut(target.id, effect) else DndEvent.EffectEnded(target.id, frame.source, null)
    return dealt(target.id, effect.caster, mapOf(damage.type to rolled), critical = false, rulebook, dice) + Occurrence.Own(ended)
}

// Whether what this effect does as its creature's turn ends is done in [round]: always, or from the round it runs out in.
private fun ActiveEffect.isDue(round: Int): Boolean = runsOut?.let { round >= it.round } ?: true

/** The damage this effect deals as its creature's turn ends; null for any other effect. */
private val ActiveEffect.damageAtTurnEnd: Modifier.DamageAtTurnEnd?
    get() = modifier as? Modifier.DamageAtTurnEnd
