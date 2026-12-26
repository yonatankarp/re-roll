package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// The moment right after a creature's turn ends, before the next one's starts, when monsters take Legendary Actions.

/** Whether [this] fight holds a monster printing Legendary Actions that play, other than the one whose turn it is. */
internal fun DndState.holdsALegendaryBesidesTheCurrent(combat: Combat, rulebook: Rulebook): Boolean =
    combat.order.any { it != combat.current && actors.getValue(it).legendary(rulebook) != null }

/**
 * The Legendary Action of the next monster that takes one in [frame]'s moment, after the turn of whoever's turn it is
 * ended: the monsters after [DndFrame.LegendaryMoment.after] in the Initiative order, round to the one whose turn ended,
 * which takes none after its own turn, are each asked in turn, one Legendary Action each. The first that can take one
 * spends a use of its Legendary Actions and of the option's own pool, walks first where the option moves, and makes the
 * option's action: its attack, each of its projectiles its own attack roll at the one foe, or the save it forces on
 * the one foe, after which the moment goes on from it, so each monster chooses once the one before has played out.
 * With none left that can, the moment is over.
 *
 * A monster takes one while it is up, not Incapacitated or halted, with a use left (of its in-lair count where the
 * fight is fought in its lair) and an option it can take: one
 * taken only once between its own turns and taken already is not, nor one whose action is a spell while it is barred
 * from spells ([barredFrom]). A save reaches the foes its save action would on its turn ([foesSaving]). After an
 * ally's turn it takes one only where no foe of its has a turn before its own.
 * It takes one whenever it can, as a monster uses them as often as it can (SRD 5.2.1, Running a Monster).
 *
 * Which option, and at whom, by simple rules, a save ranked as an attack is: one at a foe it reaches where it stands before one it reaches only
 * after the option's walk of up to half its Speed, a foe not behind three-quarters cover before one that is, then the
 * foe with the fewest Hit Points, then the one it reaches from nearest, then the option printed first, then the foe
 * first in the Initiative order. The walk provokes Opportunity Attacks as any walk does, so one may drop it before it
 * attacks; its uses are spent all the same.
 */
// shortcut: half its Speed rounds down to the 5-foot square, and every walk provokes, though a few options print a move
// that doesn't (the unicorn's Charging Horn); each plays weaker than printed.
// shortcut: an option that forces a save never walks first, nor does a party-side monster take one, as on its turn
// (none in srd52 moves); weaker than printed, upgrade when one is written and the save waits on the walk's frames.
internal fun DndState.legendaryMoment(frame: DndFrame.LegendaryMoment, rulebook: Rulebook, dice: Dice): Stepped {
    val combat = combat ?: return SystemResult()
    val order = combat.order
    val from = order.indexOf(frame.after)
    if (from < 0) return SystemResult()
    val asked = (1 until order.size).map { order[(from + it) % order.size] }.takeWhile { it != combat.current }
    asked.firstNotNullOfOrNull { legendaryActionOf(actors.getValue(it), combat, frame, rulebook, dice) }?.let { return it }
    return SystemResult()
}

/** [this] creature's Legendary Actions where it is a monster that prints some that play; null otherwise. */
private fun Actor.legendary(rulebook: Rulebook): Monster.Legendary? =
    if (build == null) statBlock(rulebook).legendary else null

// The Legendary Action [monster] takes now, as [legendaryMoment] says; null where it takes none. Before a save it forces,
// the foe's Luck Point is asked about ([luckBeforeSaving]) ahead of any use spent, and [moment] rerun with the answer.
private fun DndState.legendaryActionOf(monster: Actor, combat: Combat, moment: DndFrame.LegendaryMoment, rulebook: Rulebook, dice: Dice): Stepped? {
    val legendary = monster.legendary(rulebook) ?: return null
    val able = !monster.isUnconscious && !monster.isDead && !monster.isIncapacitated && !monster.isHalted
    if (!able || monster.spent[LEGENDARY] >= legendary.most(combat.inLairOf(monster.id)) || !monster.mayActAfter(combat, this)) return null
    val half = if (monster.isHeldInPlace) Stride(0, null) else monster.fullStride(rulebook).half()
    val walks = listOf<Walk?>(null) + monster.squaresToMove(this, rulebook, left = half)
    val known = monster.knownActions(rulebook)
    val block = monster.statBlock(rulebook)
    val takes = legendary.played.flatMap { (place, option) ->
        val id = KnownAction.Id.Printed(option.makes)
        val save = block.saveAction(option.makes)
        val open = !option.oncePerRound || monster.spent[legendaryOption(place)] == 0
        if (!open || monster.barredFrom(id, rulebook) || save != null && monster.side != Actor.Side.Enemy) return@flatMap emptyList()
        walks.filter { it == null || option.moves && save == null }.flatMap { walk ->
            val there = walk?.let { apply(DndEvent.Moved(monster.id, it.reach.square, 0)) } ?: this
            val standing = there.actors.getValue(monster.id)
            val foes = save?.let { standing.foesSaving(it, option.makes, there, rulebook) } ?: standing.foesInReach(known.single { it.id == id }, there, rulebook)
            foes.map { foe -> LegendaryChoice(place, id, walk, foe.id, there.coverAgainst(standing, foe) == Cover.ThreeQuarters, foe.hp) }
        }
    }
    val order = combat.order
    val taken = takes.minWithOrNull(
        compareBy<LegendaryChoice>({ it.walk != null }, { it.covered }, { it.hp }, { it.walk?.reach?.feet ?: 0 }, { it.place }, { order.indexOf(it.foe) }),
    ) ?: return null
    monster.saveActionOf(taken.action, rulebook)?.let { saved ->
        luckBeforeSaving(moment, saved.save.ability, taken.foe, rulebook)?.let { return SystemResult(next = listOf(it)) }
    }
    val spent = listOf(DndEvent.ResourceSpent(monster.id, LEGENDARY, 1), DndEvent.ResourceSpent(monster.id, legendaryOption(taken.place), 1))
    val moved = taken.walk?.let { walked(monster, it, 0, rulebook) } ?: SystemResult()
    // shortcut: a save made after a Legendary Action's walk is forced on its one foe alone, not on the others it may
    // print (weaker), since they would be picked where the monster stood before it walked; upgrade when the walk is
    // folded in before the others are picked.
    val made = savedFrom(monster.id, taken.action, taken.foe, rulebook, dice, moment.luck, others = taken.walk == null)?.let { saved ->
        SystemResult(saved.events, saved.next + Next.Run(DndFrame.CheckCombatEnd))
    } ?: SystemResult(next = List(block.action(taken.action.index)?.projectiles ?: 1) { Next.Run(DndFrame.AttackRoll(monster.id, taken.action, taken.foe)) })
    return SystemResult(
        events = spent.map { Occurrence.Own(it) } + moved.events + made.events,
        next = moved.next + made.next + Next.Run(DndFrame.LegendaryMoment(monster.id)),
    )
}

// Whether [this] monster may take a Legendary Action after the turn that just ended in [combat]: after a foe's, always;
// after an ally's, only where no foe of its has a turn between that one and its own.
private fun Actor.mayActAfter(combat: Combat, state: DndState): Boolean {
    val ending = state.actors.getValue(combat.current)
    if (ending.side != side) return true
    val order = combat.order
    val between = (1 until order.size).map { order[(combat.index + it) % order.size] }.takeWhile { it != id }
    return between.none { standingFoeOf(side)(state.actors.getValue(it)) }
}

// One Legendary Action a monster could take: the option at [place], its attack [action], the [walk] first, if any, the
// [foe] attacked, whether it is [covered] by three-quarters cover from there, and its Hit Points ([hp]).
private class LegendaryChoice(val place: Int, val action: KnownAction.Id.Printed, val walk: Walk?, val foe: ActorId, val covered: Boolean, val hp: Int)
