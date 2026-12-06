package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.treasure.Coins

/**
 * Something a character can carry, as a merchant and a pack see it: its [name], what it [cost]s, null for an item with
 * no price, and the Hit Points drinking it gives back, null for anything but a potion that heals.
 */
class Item(val name: String, val cost: Coins?, val healing: Amount?) {
    init {
        require(name.isNotBlank()) { "An item has a name" }
    }

    /** What a merchant pays for it: half its cost, rounded down to the copper; null when that comes to nothing. */
    val resale: Coins? get() = cost?.let { Coins.of(it.copper / 2) }?.takeIf { it > Coins.None }
}
