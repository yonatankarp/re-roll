package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice

// A stat block's actions of limited use: one that recharges, and one used so many times a day.

/**
 * How often [this] creature can use its [action]: a stat block's printed action of limited use (only a stat block knows
 * an action by its printed place); null for any other.
 */
private fun Actor.usesOf(action: KnownAction.Id, rulebook: Rulebook): Monster.Action.Uses? = when (action) {
    is KnownAction.Id.Printed -> statBlock(rulebook).actions.getOrNull(action.index)?.uses
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

private val Monster.Action.Uses.resource: Actor.Resource get() = Actor.Resource.of(pool.name)

/** Whether [this] creature has a use left of [action]: always, but for an action of limited use all of whose uses are spent. */
internal fun Actor.hasUseOf(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    usesOf(action, rulebook)?.let { spent[it.resource] < it.most } ?: true

/** What using [action] spends of [this] creature's uses: one, for an action of limited use; nothing for any other. */
internal fun Actor.useSpentOn(action: KnownAction.Id, rulebook: Rulebook): List<DndEvent> =
    listOfNotNull(usesOf(action, rulebook)?.let { DndEvent.ResourceSpent(id, it.resource, 1) })

/**
 * [this] monster's recharges as its turn starts: for each of its actions that recharges and is spent, in the order
 * printed, a d6, which gives the action back on its recharge number or more. Nothing is rolled for one not spent, nor
 * for a character. A monster comes into a fight with nothing spent, so a fight's first turn has nothing to roll for, and
 * a dead one has no turn to start.
 */
internal fun Actor.recharged(rulebook: Rulebook, dice: Dice): List<DndEvent> {
    if (build != null) return emptyList()
    return statBlock(rulebook).actions.mapNotNull { it.uses as? Monster.Action.Uses.Recharge }.flatMap { recharge ->
        val back = spent[recharge.resource] > 0 && dice.roll(Die.D6.sides) >= recharge.least
        listOfNotNull(DndEvent.ResourceRestored(id, recharge.resource, DndEvent.ResourceRestored.Restoring.All).takeIf { back })
    }
}

/** The attacks one use of [action] makes when it is of limited use: itself, once; null for any other. */
internal fun Actor.limitedRoutineOf(action: KnownAction.Id, rulebook: Rulebook): List<KnownAction.Id>? =
    usesOf(action, rulebook)?.let { listOf(action) }
