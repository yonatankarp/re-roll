package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

/**
 * What a monster's hit on [target] sets off by its stat block's Rampage, as a gnoll warrior's: when the hit [dealt]
 * damage to a creature that was already Bloodied before it, on the monster's own turn, with its Bonus Action and a use
 * of its Rampage left, it spends both, moves up to half its Speed (provoking Opportunity Attacks as any walk does) and
 * makes one attack with the attack its Rampage names, at no further cost. Nothing for a character, a monster printing
 * no Rampage, damage that only now Bloodied the target, a hit that dealt none, or a Rampage naming a spell attack while
 * the monster is barred from spells ([barredFrom]).
 *
 * Where it moves and whom it attacks, by simple rules: of its foes still standing after the hit, the one with the
 * fewest Hit Points that the attack reaches from where it stands or from a square up to half its Speed away, from the
 * nearest such square, staying put where that reaches; among foes as hurt, the one it reaches from nearest, then the
 * first in the Initiative order. With no foe it can reach, it keeps its Bonus Action and the use.
 */
// shortcut: only an attack's hit sets it off, not damage the monster deals another way (a save's, a miss's, an aura's);
// with no foe in reach after the walk it keeps the Bonus Action and the use rather than walking without attacking; and
// half its Speed rounds down to the 5-foot square. Each plays weaker than printed; upgrade when a stat block with a
// Rampage deals damage another way.
internal fun DndState.rampaged(
    attacker: ActorId,
    target: ActorId,
    dealt: List<Occurrence<DndEvent>>,
    rulebook: Rulebook,
): Stepped {
    val rampaging = actors.getValue(attacker)
    val struck = actors.getValue(target)
    val rampage = rampaging.takeIf { it.build == null }?.statBlock(rulebook)?.rampage ?: return SystemResult()
    val resource = Actor.Resource.of(rampage.uses.pool.name)
    val ready = combat?.current == attacker && rampaging.budget.bonusAction && !rampaging.isHalted &&
        rampaging.spent[resource] < rampage.uses.most && !rampaging.barredFrom(KnownAction.Id.Printed(rampage.attack), rulebook)
    val alreadyBloodied = struck.hp * 2 <= struck.maxHp(rulebook)
    if (!ready || !alreadyBloodied || dealt.damageTo(target) <= 0) return SystemResult()
    val after = afterOwn(dealt)
    val mover = after.actors.getValue(attacker)
    val attack = mover.knownActions(rulebook).single { it.id == KnownAction.Id.Printed(rampage.attack) }
    val half = if (mover.isHeldInPlace) Stride(0, null) else mover.fullStride(rulebook).half()
    val walks = listOf<Walk?>(null) + mover.squaresToMove(after, rulebook, left = half)
    val order = combat.order
    val (walk, foe) = walks.flatMap { walk ->
        val there = walk?.let { after.apply(DndEvent.Moved(attacker, it.reach.square, 0)) } ?: after
        there.actors.getValue(attacker).foesInReach(attack, there, rulebook).map { walk to it }
    }.minWithOrNull(compareBy({ it.second.hp }, { it.first?.reach?.feet ?: 0 }, { order.indexOf(it.second.id) }))
        ?: return SystemResult()
    val spent = listOf(DndEvent.BudgetSpent(attacker, Actor.Budget.Part.BonusAction), DndEvent.ResourceSpent(attacker, resource, 1))
    val moved = walk?.let { after.walked(mover, it, 0, rulebook) } ?: SystemResult()
    return SystemResult(
        events = spent.map { Occurrence.Own(it) } + moved.events,
        next = moved.next + Next.Run(DndFrame.AttackRoll(attacker, attack.id, foe.id)),
    )
}
