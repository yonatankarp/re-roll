package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * An item of the equipment folder: the [item] as a merchant and a pack see it, and the [gear] it is when a character
 * wears or wields it, null for anything else, whether it is a [tool], which a background names by its name, and its rules
 * [text], null where it has none, as armour, a shield or a weapon, its [weight] in pounds, null where none is written, and
 * for a Spell Scroll the [spell] reading it casts, null for anything else.
 */
class EquipmentEntry(
    override val id: ContentId,
    override val replaces: ContentId?,
    override val library: List<String>,
    val item: Item,
    val gear: Gear?,
    val tool: Boolean,
    val text: String?,
    val weight: Double?,
    val spell: ContentId? = null,
) : DndEntry {
    override val references: List<ContentId> get() = emptyList()

    /** What an item is when a character wears or wields it: armour, a weapon or a shield. */
    sealed interface Gear {
        class Worn(val armor: Armor) : Gear

        class Wielded(val weapon: Weapon) : Gear

        class Held(val shield: Shield) : Gear
    }
}
