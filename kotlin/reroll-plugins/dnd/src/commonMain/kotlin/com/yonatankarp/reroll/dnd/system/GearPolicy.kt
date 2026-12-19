package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * What the policy changes of its gear: attunes to a magic item, or puts on the first item that raises the character's
 * Armor Class, or keeps it and raises what its best weapon deals on a hit, on average; otherwise nothing more. It never takes off what it wears.
 */
internal fun gearPolicy(choice: GearChoice, state: DndState, rulebook: Rulebook): Option.Id {
    val better = choice.changes.firstOrNull { state.actors.getValue(ActorId.PLAYER).isBetterFor(it, rulebook) }
    return better?.option?.id ?: choice.options.last().id
}

/**
 * Whether [change] raises the Armor Class, or keeps it and raises the best weapon's hit; attuning to a magic item always
 * does, and taking off or ending attunement never does.
 */
internal fun Actor.isBetterFor(change: GearChoice.Change, rulebook: Rulebook): Boolean = when (change) {
    is GearChoice.Change.Stow, is GearChoice.Change.Unattune -> false
    is GearChoice.Change.Attune -> true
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
        .filter { it.id.isWielded }
        .maxOfOrNull { action -> action.attack.damage.sumOf { it.amount.doubledAverage(numbers) } }
        ?.coerceAtLeast(0) ?: 0
}

/** Whether this action is an attack with a weapon in hand. */
private val KnownAction.Id.isWielded: Boolean
    get() = when (this) {
        is KnownAction.Id.Wielded -> true
        is KnownAction.Id.Printed, is KnownAction.Id.Thrown, is KnownAction.Id.Cast, KnownAction.Id.UnarmedStrike,
        -> false
    }
