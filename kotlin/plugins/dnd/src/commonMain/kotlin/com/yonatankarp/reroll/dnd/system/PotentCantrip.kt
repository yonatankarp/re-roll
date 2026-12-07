package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

/** Whether this creature's miss with [action] still deals half its damage: a cantrip's, with Potent Cantrip. */
internal fun Actor.halvesItsMiss(action: KnownAction.Id): Boolean = spellOf(action)?.let(::isPotent) ?: false

/** What a successful save against this creature's [spell] leaves of its damage: half of a cantrip's with Potent Cantrip. */
internal fun Actor.savedDamageOf(spell: Spell): SavedDamage = if (isPotent(spell)) SavedDamage.Half else SavedDamage.None

private fun Actor.isPotent(spell: Spell): Boolean = spell.isCantrip && build?.passives.orEmpty().contains(Passive.PotentCantrip)

/**
 * [attacker]'s miss with its [action] at [target], dealt: each damage rolled as a hit's would be, at the cantrip's tier,
 * halved and rounded down, then dealt as [dealt] does.
 */
internal fun DndState.missDealt(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val missing = actors.getValue(attacker)
    val numbers = missing.numbers(rulebook)
    val byType = linkedMapOf<DamageType, Int>()
    missing.knownActions(rulebook).single { it.id == action }.attack.damage.forEach { damage ->
        byType[damage.type] = (byType[damage.type] ?: 0) + damage.amount.roll(numbers, dice, 1) / 2
    }
    return dealt(target, byType, critical = false, rulebook)
}
