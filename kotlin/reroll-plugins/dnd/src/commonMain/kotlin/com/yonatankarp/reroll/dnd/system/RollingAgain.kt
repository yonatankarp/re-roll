package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Reactions that make a foe whose attack roll hit roll it again, as Second Chance's.

/**
 * The Reaction [this] creature may take when [attacker]'s attack roll hits it: using the first feature it has that
 * makes a foe roll again, with a use of its pool left and, where it asks, [attacker] seen. None for a creature of its
 * own side, nor while it has no Reaction or is Incapacitated.
 * shortcut: not offered on a Critical Hit, on an Opportunity Attack, or on a roll that [spentAnything] (an Advantage
 * used up, a hiding given away), which rolled again would lose; upgrade when a roll again keeps them.
 */
internal fun Actor.rollAgainFor(attacker: Actor, critical: Boolean, spentAnything: Boolean, state: DndState, rulebook: Rulebook): Reaction.Feature? {
    if (critical || spentAnything || attacker.side == side || !budget.reaction || isIncapacitated) return null
    return build?.features.orEmpty().firstNotNullOfOrNull { feature ->
        val rolls = feature.passives.filterIsInstance<Passive.RollAgain>().firstOrNull() ?: return@firstNotNullOfOrNull null
        val sees = !rolls.seen || state.seesCreature(this, attacker, rulebook)
        Reaction.Feature(feature.id).takeIf { sees && hasUseLeft(rolls.spends, rulebook) }
    }
}

/**
 * [reactor] using [reaction]'s feature at [hit]: it spends its Reaction and a use of the feature's pool, and the
 * attacker rolls the attack again at the same target, the new roll standing.
 */
internal fun DndState.rolledAgain(reactor: Actor, reaction: Reaction.Feature, hit: DndFrame.ApplyHit): Stepped {
    val feature: Feature = reactor.build?.features.orEmpty().first { it.id == reaction.feature }
    val pool = feature.passives.filterIsInstance<Passive.RollAgain>().first().spends
    val spent = listOf(
        DndEvent.BudgetSpent(reactor.id, Actor.Budget.Part.Reaction),
        DndEvent.ResourceSpent(reactor.id, Actor.Resource.of(pool.name), 1),
    )
    // shortcut: the new roll is a fresh attack roll, so Lucky is asked about again and may cost a second point; keep the
    // first roll's luck instead if a ruling holds that a reroll takes none.
    val again = DndFrame.AttackRoll(hit.attacker, hit.action, hit.target, hit.withoutModifier, hit.slot, hit.leapt, hit.type)
    return SystemResult(events = spent.map { Occurrence.Own(it) }, next = listOf(Next.Run(again)))
}
