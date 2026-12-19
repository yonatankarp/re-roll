package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.RollBonus

/**
 * What one modifier adds to the numbers a creature's effects fold together: each a plain value, nothing by default. A
 * modifier that runs a rule of its own, as a mark, is picked out by its kind instead.
 */
data class ModifierSummary(
    /** The dice added to its rolls of one kind. */
    val rolls: RollBonus? = null,
    /** The base Armor Class it has while it wears no armour, with its Dexterity modifier. */
    val armorClassBase: Int? = null,
    /** Armor Class added. */
    val armorClassBonus: Int? = null,
    /** Hit Point maximum added. */
    val maxHpBonus: Int? = null,
    /** The damage type resisted. */
    val resists: DamageType? = null,
) {
    companion object {
        /** What a modifier that adds to none of these numbers adds. */
        val NOTHING = ModifierSummary()
    }
}
