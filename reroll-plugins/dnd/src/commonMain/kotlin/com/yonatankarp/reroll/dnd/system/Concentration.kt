package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Keeping Concentration through damage.

/**
 * The saving throw [target] makes to keep its Concentration after taking [damage] all told from one hit, when it is
 * concentrating and the hit hurt it; nothing otherwise.
 */
internal fun DndState.concentrationTested(target: ActorId, damage: Int): DndFrame.ConcentrationSave? =
    DndFrame.ConcentrationSave(target, concentrationDc(damage)).takeIf { damage > 0 && actors[target]?.concentratingOn != null }

// shortcut: a hit that sets off a fit of laughter still asks one save for both instances, against the DC of their total,
// as the hit works its own out (`hitApplied`), where each is printed to ask its own; upgrade by having it call this.
// shortcut: a stat block's damage that is sure, with no roll and no save (`sureDone`), asks for no save to keep
// Concentration, where it is printed to; upgrade by having what it deals call this.

/**
 * The saves to keep Concentration that the damage these [events] tell of calls for, to run next: for each creature hurt
 * while it concentrates, in the order they were first hurt, one for each instance of damage it took
 * ([concentrationTested]).
 */
internal fun DndState.concentrationSaves(events: List<Occurrence<DndEvent>>): List<Next.Run<DndFrame>> {
    val hurt = events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.Damaged)?.actor }.distinct()
    return hurt.flatMap { creature -> events.instancesOn(creature).mapNotNull { concentrationTested(creature, it) } }.map { Next.Run(it) }
}

/**
 * The damage of each instance [creature] took in these events. The parts of one instance come with no d20 of the
 * creature's between them, and the damage of a fit of laughter comes after the save against it, an instance of its own.
 */
private fun List<Occurrence<DndEvent>>.instancesOn(creature: ActorId): List<Int> = fold(listOf(0)) { taken, occurrence ->
    val rolled = ((occurrence as? Occurrence.Own)?.event as? DndEvent.RollReported)?.actor == creature
    if (rolled) taken + 0 else taken.dropLast(1) + (taken.last() + listOf(occurrence).takenBy(creature))
}

/** The DC of a Constitution save to keep Concentration through [damage]: half of it, rounded down, at least 10 and at most 30. */
internal fun concentrationDc(damage: Int): Dc = Dc.of((damage / 2).coerceIn(LOWEST_DC, HIGHEST_DC))

/**
 * [frame]'s creature tries to keep its Concentration: a creature that is down loses it without a roll, and one still up
 * makes a Constitution save against the DC and loses it on a failure, a Luck Point spent on it first where it may
 * ([beforeTheRoll]). One no longer concentrating makes no save.
 */
internal fun DndState.concentrationSaved(
    frame: DndFrame.ConcentrationSave,
    rulebook: Rulebook,
    dice: Dice,
): Stepped {
    val actor = actors.getValue(frame.actor)
    if (actor.concentratingOn == null) return SystemResult()
    val ended = DndEvent.ConcentrationEnded(actor.id)
    if (actor.isDown) return SystemResult(events = listOf(Occurrence.Own(ended)))
    val matters = !actor.isIncapacitated && !actor.savesWithAdvantage(Ability.Constitution, rulebook)
    actor.beforeTheRoll(frame, Passive.Lucky.Test.Save, matters, rulebook)?.let { return SystemResult(next = listOf(it)) }
    val spent = actor.luckSpent(frame.luck, Passive.Lucky.Test.Save, rulebook)
    val thrown = actor.rollSave(Ability.Constitution, frame.dc, this, rulebook, dice, advantage = actor.spendsLuck(frame.luck, Passive.Lucky.Test.Save, rulebook))
    val rolled = thrown.events + listOfNotNull(ended.takeUnless { thrown.saved })
    return SystemResult(events = spent + rolled.map { Occurrence.Own(it) })
}

private const val LOWEST_DC = 10
private const val HIGHEST_DC = 30
