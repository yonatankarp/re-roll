package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.state.Actor

/** The armour this creature wears: what it carries, less one copy for each item stowed, that is armour. */
internal fun Actor.armourWorn(rulebook: Rulebook): List<Armor> {
    val atHand = inventory.items.toMutableList()
    inventory.stowed.forEach { atHand.remove(it) }
    return atHand.mapNotNull(rulebook::armor)
}
