package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What the policy puts on of what was found: the first item that raises the character's Armor Class, or keeps it and
 * raises what its best weapon deals on a hit, on average; otherwise nothing more.
 */
internal fun gearPolicy(choice: GearChoice, state: DndState, rulebook: Rulebook): Option.Id {
    val player = state.actors.getValue(ActorId.PLAYER)
    val armorClass = player.armorClass(rulebook)
    val hit = player.bestWeaponHit(rulebook)
    val better = choice.equippable.firstOrNull {
        val stowed = player.stowedAfterEquipping(it.item, rulebook)
        val after = player.copy(inventory = Actor.Inventory(player.inventory.items, stowed))
        val armorClassAfter = after.armorClass(rulebook)
        armorClassAfter > armorClass || (armorClassAfter == armorClass && after.bestWeaponHit(rulebook) > hit)
    }
    return (better?.option ?: GearChoice.CARRY_ON).id
}

/** Twice the most one of its weapons deals on a hit, on average: none without a weapon at hand. */
private fun Actor.bestWeaponHit(rulebook: Rulebook): Int {
    val numbers = numbers(rulebook)
    return knownActions(rulebook)
        .filter { it.id is KnownAction.Id.Wielded }
        .maxOfOrNull { action -> action.attack.damage.sumOf { it.amount.doubledAverage(numbers) } }
        ?.coerceAtLeast(0) ?: 0
}
