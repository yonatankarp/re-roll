package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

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
 * makes a Constitution save against the DC and loses it on a failure. One no longer concentrating makes no save.
 */
internal fun DndState.concentrationSaved(
    frame: DndFrame.ConcentrationSave,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val actor = actors.getValue(frame.actor)
    if (actor.concentratingOn == null) return emptyList()
    val ended = DndEvent.ConcentrationEnded(actor.id)
    if (actor.isDown) return listOf(Occurrence.Own(ended))
    val thrown = actor.rollSave(Ability.Constitution, frame.dc, this, rulebook, dice)
    val rolled = listOfNotNull(thrown.rolled) + listOfNotNull(ended.takeUnless { thrown.saved })
    return rolled.map { Occurrence.Own(it) }
}

private const val LOWEST_DC = 10
private const val HIGHEST_DC = 30
