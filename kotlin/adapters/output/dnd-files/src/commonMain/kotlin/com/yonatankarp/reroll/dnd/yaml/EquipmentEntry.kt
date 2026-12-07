package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * An item of the equipment folder: the [item] as a merchant and a pack see it, and the [gear] it is when a character
 * wears or wields it, null for anything else.
 */
class EquipmentEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    val item: Item,
    val gear: Gear?,
    notPlayed: List<NotPlayedYet>,
) : DndEntry {
    override val notPlayed: List<NotPlayedYet> = notPlayed.toList()

    override val references: List<ContentId> get() = emptyList()

    /** What an item is when a character wears or wields it: armour, a weapon or a shield. */
    sealed interface Gear {
        class Worn(val armor: Armor) : Gear

        class Wielded(val weapon: Weapon) : Gear

        class Held(val shield: Shield) : Gear
    }
}
