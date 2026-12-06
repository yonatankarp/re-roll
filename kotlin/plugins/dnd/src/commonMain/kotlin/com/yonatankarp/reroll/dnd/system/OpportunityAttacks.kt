package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/** An Opportunity Attack a creature leaving [foe]'s reach gives it, made with its [action]. */
internal class OpportunityAttack(val foe: Actor, val action: KnownAction.Id)

/**
 * The Opportunity Attacks [mover] provokes taking [walk] from where it stands: from each foe, in the Initiative order,
 * whose reach some step of the walk leaves, but not from one it drags along, which never leaves its reach.
 */
internal fun DndState.provokedByWalking(mover: Actor, walk: Walk, rulebook: Rulebook): List<OpportunityAttack> {
    val start = combat?.placement?.positions?.get(mover.id) ?: return emptyList()
    val steps = listOf(start) + walk.reach.path
    val dragged = walk.dragged.map { it.actor }.toSet()
    return provoked(mover, rulebook) { reach, foe ->
        steps.zipWithNext().any { (from, to) -> from.feetTo(foe) <= reach && to.feetTo(foe) > reach }
    }.filter { it.foe.id !in dragged }
}

/**
 * The Opportunity Attacks [mover] provokes running from the fight: from each foe, in the Initiative order, that has it
 * in reach. One with no square is in reach of every foe that has one.
 */
internal fun DndState.provokedByFleeing(mover: Actor, rulebook: Rulebook): List<OpportunityAttack> {
    val start = combat?.placement?.positions?.get(mover.id)
    return provoked(mover, rulebook) { reach, foe -> (start?.feetTo(foe) ?: 0) <= reach }
}

/**
 * The Opportunity Attacks [mover] provokes from each foe it [leaves] the reach of: none once it took the Disengage, nor
 * while it is Invisible or hidden. A foe makes one with its Reaction, and not while it is down, Incapacitated or
 * Blinded, nor when it has no square. It attacks with the first action it knows that is not a spell and reaches 10 feet
 * or less, of those whose reach the mover leaves.
 */
private fun DndState.provoked(
    mover: Actor,
    rulebook: Rulebook,
    leaves: (reach: Int, foe: Square) -> Boolean,
): List<OpportunityAttack> {
    val combat = combat ?: return emptyList()
    val unseen = mover.has(Condition.Invisible) || mover.took(Tactic.Hide) > 0
    if (mover.took(Tactic.Disengage) > 0 || unseen) return emptyList()
    return combat.order.map(actors::getValue).filter { it.side != mover.side }.mapNotNull { foe ->
        val at = combat.placement.positions[foe.id]
        if (at == null || !foe.budget.reaction || foe.isDown || foe.isIncapacitated || foe.has(Condition.Blinded)) {
            return@mapNotNull null
        }
        foe.knownActions(rulebook)
            .firstOrNull {
                !it.id.isSpell && it.attack.range.isMelee && leaves(it.attack.range.feet, at)
            }
            ?.let { OpportunityAttack(foe, it.id) }
    }
}
