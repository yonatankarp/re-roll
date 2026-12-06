package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What the policy changes of its gear: puts on the first item that raises the character's Armor Class, or keeps it and
 * raises what its best weapon deals on a hit, on average; otherwise nothing more. It never takes off what it wears.
 */
internal fun gearPolicy(choice: GearChoice, state: DndState, rulebook: Rulebook): Option.Id {
    val better = choice.changes.firstOrNull { state.actors.getValue(ActorId.PLAYER).isBetterFor(it, rulebook) }
    return better?.option?.id ?: choice.options.last().id
}

/**
 * What the policy does in a Short Rest: spends a Hit Die while it may, then changes gear when some change makes the
 * character better, and otherwise finishes resting.
 */
internal fun shortRestPolicy(choice: ShortRestChoice, state: DndState, rulebook: Rulebook): Option.Id {
    val player = state.actors.getValue(ActorId.PLAYER)
    return when {
        choice.die != null -> ShortRestChoice.SPEND
        choice.gear && player.changes(rulebook, found = null).any { player.isBetterFor(it, rulebook) } ->
            ShortRestChoice.CHANGE_GEAR.id
        else -> ShortRestChoice.FINISH.id
    }
}

/** Whether [change] raises the Armor Class, or keeps it and raises the best weapon's hit; taking off never does. */
private fun Actor.isBetterFor(change: GearChoice.Change, rulebook: Rulebook): Boolean = when (change) {
    is GearChoice.Change.Stow -> false
    is GearChoice.Change.Equip -> {
        val after = copy(inventory = Actor.Inventory(inventory.items, stowedAfterEquipping(change.item, rulebook)))
        val armorClassAfter = after.armorClass(rulebook)
        val armorClass = armorClass(rulebook)
        armorClassAfter > armorClass ||
            (armorClassAfter == armorClass && after.bestWeaponHit(rulebook) > bestWeaponHit(rulebook))
    }
}

/** Twice the most one of its weapons deals on a hit, on average: none without a weapon at hand. */
private fun Actor.bestWeaponHit(rulebook: Rulebook): Int {
    val numbers = numbers(rulebook)
    return knownActions(rulebook)
        .filter { it.id is KnownAction.Id.Wielded }
        .maxOfOrNull { action -> action.attack.damage.sumOf { it.amount.doubledAverage(numbers) } }
        ?.coerceAtLeast(0) ?: 0
}
