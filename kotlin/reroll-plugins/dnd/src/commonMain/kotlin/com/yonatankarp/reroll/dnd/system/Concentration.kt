package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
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
    val rolled = listOfNotNull(thrown.rolled) + listOfNotNull(ended.takeUnless { thrown.saved })
    return SystemResult(events = spent + rolled.map { Occurrence.Own(it) })
}

private const val LOWEST_DC = 10
private const val HIGHEST_DC = 30
