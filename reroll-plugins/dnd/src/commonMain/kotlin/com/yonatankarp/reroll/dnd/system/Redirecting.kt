package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// A stat block's Reaction that hands an attack on to an ally, as a goblin boss's Redirect Attack.

private const val REDIRECT_FEET = 5
private val REDIRECT_SIZES = setOf(Size.Small, Size.Medium)

/**
 * The attack [frame] makes at [target] handed on, before it is rolled, where [target]'s stat block prints a Redirect
 * ([Monster.Redirect]) and it sees the attacker: its Reaction spent on it, it and the first ally in the Initiative order
 * that is up, Small or Medium, within 5 feet of it and not the attacker swap places, and the attack is made at that ally instead. Taken
 * at once, never asked; none while [target] is Incapacitated or has no Reaction, nor for an Opportunity Attack,
 * a roll made again or one a Luck Point was already asked about.
 */
internal fun DndState.redirected(frame: DndFrame.AttackRoll, target: Actor, rulebook: Rulebook): Stepped? {
    if (frame.opportunity || frame.again || frame.luck != null) return null
    // A down target is never here: the attack's aim has turned from it already.
    if (target.build != null || target.isIncapacitated || !target.budget.reaction) return null
    val place = target.statBlock(rulebook).redirects.keys.firstOrNull() ?: return null
    val attacker = actors[frame.attacker] ?: return null
    if (!seesCreature(target, attacker, rulebook)) return null
    val ally = combat?.order.orEmpty().mapNotNull { actors[it] }.firstOrNull {
        it.id != target.id && it.id != attacker.id && it.side == target.side && !it.isDown && it.size(rulebook) in REDIRECT_SIZES &&
            feetBetween(target, it) <= REDIRECT_FEET
    } ?: return null
    val here = squareOf(target) ?: return null
    val there = squareOf(ally) ?: return null
    val events = listOf(
        DndEvent.BudgetSpent(target.id, Actor.Budget.Part.Reaction, place = place),
        DndEvent.Moved(target.id, there, 0),
        DndEvent.Moved(ally.id, here, 0),
    )
    return SystemResult(events = events.map { Occurrence.Own(it) }, next = listOf(Next.Run(frame.copy(target = ally.id))))
}
