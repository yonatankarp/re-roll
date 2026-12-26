package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.sight.blindedTo
import com.yonatankarp.reroll.dnd.sight.sees
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.sight.unseenInvisible
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

/** An Opportunity Attack a creature leaving [foe]'s reach gives it, made with its [action]. */
internal class OpportunityAttack(val foe: Actor, val action: KnownAction.Id)

/** [attack]'s roll at [mover], provoked from the square it stands on now, as it sets out. */
internal fun DndState.rollOf(attack: OpportunityAttack, mover: ActorId): DndFrame.AttackRoll = DndFrame.AttackRoll(
    attack.foe.id, attack.action, mover, opportunity = true, provokedFrom = combat?.placement?.positions?.get(mover),
)

// shortcut: Opportunity Attacks whose reaches the walk leaves on the same step come in the Initiative order, where in print
// (Simultaneous Effects) the creature whose turn it is chooses their order: weaker than printed for the player (the
// mover's choice not offered); for a monster mover, one order the DM could pick. Upgrade by asking that creature (#332).

/**
 * The Opportunity Attacks [mover] provokes taking [walk] from where it stands: from each foe whose reach some step of
 * the walk leaves, in the order the walk first leaves them (the Initiative order for reaches it leaves on the same step), but
 * not from one it drags along, which never leaves its reach.
 */
internal fun DndState.provokedByWalking(mover: Actor, walk: Walk, rulebook: Rulebook): List<OpportunityAttack> {
    val positions = combat?.placement?.positions.orEmpty()
    val start = positions[mover.id] ?: return emptyList()
    val steps = (listOf(start) + walk.reach.path).zipWithNext()
    val dragged = walk.dragged.map { it.actor }.toSet()
    val leftAt = { reach: Int, foe: Square -> steps.indexOfFirst { (from, to) -> from.feetTo(foe) <= reach && to.feetTo(foe) > reach } }
    return provoked(mover, rulebook) { reach, foe -> leftAt(reach, foe) >= 0 }
        .filter { it.foe.id !in dragged }
        .sortedBy { attack ->
            val reach = attack.foe.knownActions(rulebook).first { it.id == attack.action }.attack.range.feet
            leftAt(reach, positions.getValue(attack.foe.id))
        }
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
 * The Opportunity Attacks [mover] provokes from each foe it [leaves] the reach of, among those it would [threaten]
 * it, with the first action it knows, of those whose reach the mover leaves.
 */
private fun DndState.provoked(
    mover: Actor,
    rulebook: Rulebook,
    leaves: (reach: Int, foe: Square) -> Boolean,
): List<OpportunityAttack> = threats(mover, rulebook).mapNotNull { (foe, at) ->
    foe.opportunityActions(rulebook).firstOrNull { leaves(it.attack.range.feet, at) }?.let { OpportunityAttack(foe, it.id) }
}

/**
 * The foes, with their squares, that would make an Opportunity Attack on [mover] leaving their reach, in the
 * Initiative order: none on its own turn once it took the Disengage, which lasts the rest of that turn only, nor while
 * it is hidden. A foe makes one with its Reaction, and only on a mover it sees: not while the foe is Blinded beyond its
 * Blindsight, the mover is Invisible to it or stands where it is too dark for it; nor while the foe is down or
 * Incapacitated, nor while an effect bars it from them, nor while the mover has it Charmed, nor when it has no square.
 * It attacks with an action it knows that is not a spell, a stat block's spell attack among them, and reaches 10 feet
 * or less; not with a bare Unarmed Strike when it keeps its Reaction for a spell, as Shield.
 */
private fun DndState.threats(mover: Actor, rulebook: Rulebook): List<Pair<Actor, Square>> {
    val combat = combat ?: return emptyList()
    if ((mover.took(Tactic.Disengage) > 0 && combat.current == mover.id) || mover.hiddenAt != null) return emptyList()
    return combat.order.map(actors::getValue).filter { it.side != mover.side }.mapNotNull { foe ->
        val at = combat.placement.positions[foe.id]
        val unseen = blindedTo(foe, mover, rulebook) || unseenInvisible(mover, foe, rulebook) ||
            !sees(foe, squareOf(mover), rulebook)
        val barred = foe.effects.any { it.modifier == Modifier.NoOpportunityAttacks }
        if (at == null || !foe.budget.reaction || foe.isDown || foe.isIncapacitated || unseen || barred ||
            foe.charmedBy(mover)
        ) {
            null
        } else {
            foe to at
        }
    }
}

// shortcut: each reach a way leaves is tolled, so a way leaving one foe's reach twice tolls as much as a way leaving two
// foes' once, and the cheaper of the two may be walked though it provokes more. Upgrade by tolling each foe once along a
// way, a search over the foes left, if a seed or a picture shows it.

/**
 * How many foes a step of [mover]'s from one square to the next provokes an Opportunity Attack from, by leaving the
 * reach of an action it would make one with, as [provokedByWalking] finds them; not those it drags along ([spared]), nor
 * those its side doesn't know of, so the way it picks gives away no foe hidden from it.
 */
internal fun DndState.provocations(mover: Actor, rulebook: Rulebook, spared: Set<ActorId> = emptySet()): (Square, Square) -> Int {
    val known = knownFoeOf(mover.side, rulebook)
    val reaches = threats(mover, rulebook).filter { (foe, _) -> foe.id !in spared && known(foe) }
        .map { (foe, at) -> at to foe.opportunityActions(rulebook).map { it.attack.range.feet } }
    return { from, to -> reaches.count { (at, feet) -> feet.any { from.feetTo(at) <= it && to.feetTo(at) > it } } }
}

/**
 * The actions this creature may make an Opportunity Attack with, in the order it knows them: those that are not a spell,
 * cast or printed in its stat block, and reach 10 feet or less, but not a bare Unarmed Strike when it keeps its
 * Reaction for a spell, as Shield.
 */
internal fun Actor.opportunityActions(rulebook: Rulebook): List<KnownAction> {
    val spared = keepsItsReaction(rulebook)
    return knownActions(rulebook).filter {
        !it.id.isSpell && !castsAPrintedSpell(it.id, rulebook) && it.attack.range.isMelee &&
            !(spared && it.id == KnownAction.Id.UnarmedStrike)
    }
}
