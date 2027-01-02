package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.dice.Dice

// A stat block's actions of limited use: one that recharges, and one used so many times a day. Each is counted in the
// pool of the stat block played now ([poolOf]), so a form's uses are never its bearer's.

/**
 * How often [this] creature can use its [action]: a stat block's printed action of limited use (only a stat block knows
 * an action by its printed place); null for any other.
 */
private fun Actor.usesOf(action: KnownAction.Id, rulebook: Rulebook): Monster.Action.Uses? = when (action) {
    is KnownAction.Id.Printed -> statBlock(rulebook).usesAt(action.index)
    is KnownAction.Id.Wielded, is KnownAction.Id.Thrown, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> null
}

/** Whether [this] creature has a use left of [action]: always, but for an action of limited use all of whose uses are spent. */
internal fun Actor.hasUseOf(action: KnownAction.Id, rulebook: Rulebook): Boolean =
    usesOf(action, rulebook)?.let { spent[poolOf(it.pool.name)] < it.most } ?: true

/** What using [action] spends of [this] creature's uses: one, for an action of limited use; nothing for any other. */
internal fun Actor.useSpentOn(action: KnownAction.Id, rulebook: Rulebook): List<DndEvent> =
    listOfNotNull(usesOf(action, rulebook)?.let { DndEvent.ResourceSpent(id, poolOf(it.pool.name), 1) })

/**
 * [this] creature's recharges as its turn starts: for each action that recharges of the stat block it plays now, spent
 * in that stat block's pool, in the order printed, a d6, which gives the action back on its recharge number or more.
 * Nothing is rolled for one not spent, for what another stat block spent (a form's, out of it, or its bearer's own, in
 * one), nor for a character in no form. A monster comes into a fight with nothing spent, so a fight's first turn has
 * nothing to roll for, and a dead one has no turn to start.
 */
// shortcut: a stat block's recharges roll only on its creature's turns while it plays that stat block, so what a form
// spent stays spent after it ends, until its own recharge in the form or a rest (weaker than printed, where a monster's
// recharge is its own whatever it becomes); upgrade if forms keep their own clocks.
internal fun Actor.recharged(rulebook: Rulebook, dice: Dice): List<DndEvent> {
    if (build != null && form == null) return emptyList()
    return statBlock(rulebook).recharges.flatMap { recharge ->
        val pool = poolOf(recharge.pool.name)
        val back = spent[pool] > 0 && dice.roll(Die.D6.sides) >= recharge.least
        listOfNotNull(DndEvent.ResourceRestored(id, pool, DndEvent.ResourceRestored.Restoring.All).takeIf { back })
    }
}

/**
 * The pools of [this] creature's stat blocks whose uses finishing [rest] gives back ([Monster.poolsBackAfter]): its own
 * stat block's, in their own names, and the form's it is in, in the form's ([poolOf]); and after a Long Rest its
 * Legendary Resistance's, which it uses so many times a day, where the stat block it plays now prints one.
 */
internal fun Actor.statBlockPoolsBack(rest: Rest, rulebook: Rulebook): List<Actor.Resource> =
    monster?.let { ownStatBlock(rulebook).poolsBackAfter(rest).map { Actor.Resource.of(it.name) } }.orEmpty() +
        form?.let { statBlock(rulebook).poolsBackAfter(rest).map { poolOf(it.name) } }.orEmpty() +
        listOfNotNull(LEGENDARY_RESISTANCE.takeIf { rest == Rest.Long && playedStatBlock(rulebook)?.legendaryResistance != null })

/** The attacks one use of [action] makes when it is of limited use: itself, once; null for any other. */
internal fun Actor.limitedRoutineOf(action: KnownAction.Id, rulebook: Rulebook): List<KnownAction.Id>? =
    usesOf(action, rulebook)?.let { listOf(action) }
