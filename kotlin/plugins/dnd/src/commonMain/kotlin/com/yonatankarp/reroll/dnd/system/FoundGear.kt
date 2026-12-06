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

// Treasure found, and the choice after it of what to put on: only what was just found, so the moment stays short.

/**
 * The party finds [treasure]: its gold, and its gold for each living member of the party, the summoned left out, and
 * the player's character takes the items, its weapons, armour and shields into the pack until put on. Then the gear
 * step.
 */
internal fun found(
    treasure: DndEffect.Treasure,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val living = state.actors.values.count { it.side == Actor.Side.Party && it.monster == null && !it.isDead }
    val gold = treasure.gold + treasure.goldEach * living
    val items = treasure.items
    val event = DndEvent.TreasureFound(ActorId.PLAYER, gold, items, items.filter(rulebook::isGear))
    return SystemResult(
        events = listOf(Occurrence.Own(event)),
        next = listOf(Next.Run(DndFrame.GearStep(0, gold, items))),
    )
}

/** What was found, as the player is told, and what of it the player's character can put on, or carrying on. */
internal fun gearStep(step: DndFrame.GearStep, state: DndState, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val player = checkNotNull(state.actors[ActorId.PLAYER]) { "The player has no character" }
    val choice = GearChoice(step, player.equippable(step.items, rulebook))
    val gold = listOf(step.gold).filter { it > Coins.None }.map(Coins::toString)
    val told = (gold + step.items.map { rulebook.itemNamed(it).name }).joinToString(", ").ifEmpty { "nothing of value" }
    return Decision(
        "dnd5.5e:found:${player.inventory.items.size}:${step.step}",
        player.id,
        "Found: $told.",
        choice.options,
        choice,
    )
}

/** The player's character puts on [equip]'s item, then chooses again. */
internal fun equipped(
    equip: DndFrame.Equip,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val player = state.actors.getValue(ActorId.PLAYER)
    val changed = DndEvent.GearChanged(player.id, player.stowedAfterEquipping(equip.item, rulebook))
    return SystemResult(events = listOf(Occurrence.Own(changed)), next = listOf(Next.Run(equip.step.next())))
}

/**
 * What of [found] this creature can put on, in the order it first came by each, once each: what is in its pack and it
 * can use, any weapon, and armour or a shield it is trained with, but not a second suit of the armour or a second of
 * the shield it already has on, which would only change places with it.
 */
private fun Actor.equippable(found: List<ContentId>, rulebook: Rulebook): List<GearChoice.Equippable> {
    val training = build?.armorTraining
    val atHand = atHand()
    return inventory.items.distinct().filter { item ->
        val armor = rulebook.armor(item)
        val wearable = when {
            rulebook.weapon(item) != null -> true
            armor != null -> training?.covers(armor) == true && item !in atHand
            rulebook.shield(item) != null -> training?.shields == true && item !in atHand
            else -> false
        }
        item in found && item in inventory.stowed && wearable
    }.map { GearChoice.Equippable(it, rulebook.itemNamed(it).name) }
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
