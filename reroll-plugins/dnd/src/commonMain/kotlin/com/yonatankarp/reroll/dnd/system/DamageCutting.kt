package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice

// A stat block's Reaction that cuts the damage of an attack that hits it, as Deflect Missile: taken at once, never asked.

/**
 * The damage cut [this] creature takes against a hit of [attack] that deals [parts] of damage, by its printed place: the
 * first its stat block prints that holds against the attack (a ranged one, where the cut is only against those, and one
 * dealing a type of damage it is printed against, where it is printed against any) and has a use left. None for a
 * creature with no stat block, as a hero, nor while it has no Reaction or is Incapacitated.
 */
internal fun Actor.damageCutAgainst(attack: Attack, parts: List<Map<DamageType, Int>>, rulebook: Rulebook): Map.Entry<Int, Monster.DamageCut>? {
    // shortcut: an attack is taken as ranged only where it prints a long range (`Attack.Range.normal`), never by its reach
    // alone, so a ranged-only cut answers no long-reach melee attack and no ranged attack printed with one range only, as
    // most ranged spell attacks are: the weaker side of the doubt. Upgrade: give attacks a melee or ranged kind (#285).
    if (!budget.reaction || isIncapacitated) return null
    val statBlock = monster?.let(rulebook::monster) ?: return null
    val dealt = parts.flatMap { hits -> hits.filterValues { it > 0 }.keys }.toSet()
    return statBlock.damageCuts.entries.firstOrNull { (place, cut) ->
        (!cut.ranged || attack.range.normal != null) && (cut.against.isEmpty() || cut.against.any { it in dealt }) &&
            hasUseOf(KnownAction.Id.Printed(place), rulebook)
    }
}

/**
 * The [parts] of a hit of [attack] on [target] as it answers them: where it takes a damage cut ([damageCutAgainst]), its
 * Reaction spent on the cut's place and a use of it where its uses are limited, and the cut's amount rolled on [dice]
 * and taken off the parts in the order they are dealt, each type in turn, none below 0; null where it takes none, or
 * the hit deals no damage to cut.
 */
internal fun cut(parts: List<Map<DamageType, Int>>, attack: Attack, target: Actor, rulebook: Rulebook, dice: Dice): Cut? {
    if (parts.sumOf { it.values.sum() } <= 0) return null
    val (place, damageCut) = target.damageCutAgainst(attack, parts, rulebook) ?: return null
    val spent = listOf(DndEvent.BudgetSpent(target.id, Actor.Budget.Part.Reaction, place = place)) +
        target.useSpentOn(KnownAction.Id.Printed(place), rulebook)
    var left = maxOf(0, damageCut.amount.roll(target.numbers(rulebook), dice, 1))
    val lessened = parts.map { hits ->
        hits.mapValuesTo(linkedMapOf()) { (_, amount) ->
            val taken = minOf(amount, left)
            left -= taken
            amount - taken
        }
    }
    return Cut(spent, lessened)
}

/** A hit's damage cut: what the target [spent] on it, and the [parts] of damage left to deal. */
internal class Cut(val spent: List<DndEvent>, val parts: List<Map<DamageType, Int>>)
