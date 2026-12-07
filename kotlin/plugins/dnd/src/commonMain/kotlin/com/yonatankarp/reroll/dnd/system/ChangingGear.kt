package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.lessOne
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Changing gear: after a find, only putting on what was just found, so the moment stays short; at rest, putting on
// and taking off anything carried.

/** What the player's character is asked at [step]: what was found, or its gear at rest, and what it can change. */
internal fun gearStep(step: DndFrame.ChoosingGear, state: DndState, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val player = checkNotNull(state.actors[ActorId.PLAYER]) { "The player has no character" }
    val carried = player.inventory.items.size
    return when (step) {
        is DndFrame.GearStep -> {
            val choice = GearChoice(step, player.changes(rulebook, step.items))
            val gold = listOf(step.gold).filter { it > Coins.None }.map(Coins::toString)
            val names = step.items.map { rulebook.itemNamed(it).name }
            val told = (gold + names).joinToString(", ").ifEmpty { "nothing of value" }
            Decision("dnd5.5e:found:$carried:${step.step}", player.id, "Found: $told.", choice.options, choice)
        }
        is DndFrame.GearAtRest -> {
            val choice = GearChoice(step, player.changes(rulebook, found = null))
            Decision("dnd5.5e:gear:$carried:${step.step}", player.id, "Change your gear.", choice.options, choice)
        }
    }
}

/** The player's character puts on [equip]'s item, then chooses again. */
internal fun equipped(
    equip: DndFrame.Equip,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val player = state.actors.getValue(ActorId.PLAYER)
    val changed = DndEvent.GearChanged(player.id, player.stowedAfterEquipping(equip.item, rulebook))
    return SystemResult(events = listOf(Occurrence.Own(changed)), next = listOf(Next.Run(again(equip.step))))
}

/** The player's character puts [stow]'s item in its pack, then chooses again. */
internal fun stowed(stow: DndFrame.Stow, state: DndState): SystemResult<DndEvent, DndFrame, DndResume> {
    val player = state.actors.getValue(ActorId.PLAYER)
    val changed = DndEvent.GearChanged(player.id, player.inventory.stowed + stow.item)
    return SystemResult(events = listOf(Occurrence.Own(changed)), next = listOf(Next.Run(again(stow.step))))
}

/** Whether the player's character has anything to put on: changing gear at rest is offered only then. */
internal fun Actor.hasGearToPutOn(rulebook: Rulebook): Boolean =
    changes(rulebook, found = null).any { change ->
        when (change) {
            is GearChoice.Change.Equip -> true
            is GearChoice.Change.Stow -> false
        }
    }

/**
 * What this creature can change of its gear, item by item in the order it first came by each, once each: putting on
 * what is in its pack and it can use, any weapon, and armour or a shield it is trained with, but not a second suit of
 * the armour or a second of the shield it already has on, which would only change places with it; then, at rest,
 * putting what it has at hand in the pack. After a find, only what was [found] is offered, and only to be put on.
 */
internal fun Actor.changes(rulebook: Rulebook, found: List<ContentId>?): List<GearChoice.Change> {
    val training = build?.armorTraining
    val atHand = atHand()
    return inventory.items.distinct().filter { found == null || it in found }.flatMap { item ->
        val armor = rulebook.armor(item)
        val weapon = rulebook.weapon(item) != null
        val shield = rulebook.shield(item) != null
        val wearable = when {
            weapon -> true
            armor != null -> training?.covers(armor) == true && item !in atHand
            shield -> training?.shields == true && item !in atHand
            else -> false
        }
        val name = rulebook.itemNamed(item).name
        val equip = if (item in inventory.stowed && wearable) listOf(GearChoice.Change.Equip(item, name)) else emptyList()
        val worn = (weapon || armor != null || shield) && item in atHand
        val stow = if (found == null && worn) listOf(GearChoice.Change.Stow(item, name)) else emptyList()
        equip + stow
    }
}

/** The pack once [item] is taken out of it and put on: putting on armour or a shield stows whatever of it was worn. */
internal fun Actor.stowedAfterEquipping(item: ContentId, rulebook: Rulebook): List<ContentId> {
    val replaced = when {
        rulebook.armor(item) != null -> atHand().filter { rulebook.armor(it) != null }
        rulebook.shield(item) != null -> atHand().filter { rulebook.shield(it) != null }
        else -> emptyList()
    }
    return inventory.stowed.lessOne(item) + replaced
}

/** The same moment to choose, once more. */
private fun again(step: DndFrame.ChoosingGear): DndFrame.ChoosingGear = when (step) {
    is DndFrame.GearStep -> DndFrame.GearStep(step.step + 1, step.gold, step.items)
    is DndFrame.GearAtRest -> DndFrame.GearAtRest(step.step + 1)
}
