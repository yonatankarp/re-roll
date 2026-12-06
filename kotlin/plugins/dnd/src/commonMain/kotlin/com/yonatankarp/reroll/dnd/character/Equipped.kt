package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.kernel.content.ContentId

/** Something a character has on and to hand, not stowed. */
sealed interface Equipped {
    /** A weapon, named by its content, as its actions are. */
    class Wielded(val id: ContentId, val weapon: Weapon) : Equipped

    class Worn(val armor: Armor) : Equipped

    class Held(val shield: Shield) : Equipped
}
