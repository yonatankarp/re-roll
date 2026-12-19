package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.treasure.Coins

/**
 * Something a character can carry, as a merchant and a pack see it: its [name], what it [cost]s, null for an item with
 * no price, and the Hit Points drinking it gives back, null for anything but a potion that heals. A magic item may add
 * [bonuses] to its bearer's numbers while carried at hand, and one that needs [attunement] adds them only to a bearer
 * attuned to it.
 */
class Item(
    val name: String,
    val cost: Coins?,
    val healing: Amount?,
    val attunement: Boolean = false,
    bonuses: List<Bonus> = emptyList(),
) {
    val bonuses: List<Bonus> = bonuses.toList()

    init {
        require(name.isNotBlank()) { "An item has a name" }
    }

    /** What a merchant pays for it: half its cost, rounded down to the copper; null when that comes to nothing. */
    val resale: Coins? get() = cost?.let { Coins.of(it.copper / 2) }?.takeIf { it > Coins.None }

    /** What it adds to [to], each of its bonuses to it together; 0 for none. */
    fun bonusTo(to: Bonus.To): Int = bonuses.filter { it.to == to }.sumOf { it.amount }

    /** An [amount] a magic item adds [to] one of its bearer's numbers. */
    data class Bonus(val to: To, val amount: Int) {
        init {
            require(amount >= 1) { "A bonus adds at least 1, not $amount" }
        }

        /** What a bonus adds to. */
        enum class To { ArmorClass, SavingThrows }
    }
}
