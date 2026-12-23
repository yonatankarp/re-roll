package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins

/**
 * Something a character can carry, as a merchant and a pack see it: its [name], what it [cost]s, null for an item with
 * no price, and the Hit Points drinking it gives back, null for anything but a potion that heals. A magic item may add
 * [bonuses] to its bearer's numbers while carried at hand, and one that needs [attunement] adds them only to a bearer
 * attuned to it. Its [category] and [rarity], where its file gives them, say what it is and how rare, and change nothing
 * in play. A Spell Scroll holds the [spell] reading it casts, once, without a spell slot; null for anything else. Its
 * [weight] in pounds, who may attune to it ([attunementBy]), as its file writes it, and whether a tool is one of the
 * Artisan's Tools ([artisan]) are kept to be read, and play nothing yet; each null or false where none is written. A tool's
 * [toolAbility] is the ability a check made with it uses; null for anything else.
 */
class Item(
    val name: String,
    val cost: Coins?,
    val healing: Amount?,
    val attunement: Boolean = false,
    bonuses: List<Bonus> = emptyList(),
    val category: Category? = null,
    val rarity: Rarity? = null,
    val spell: Spell? = null,
    val weight: Double? = null,
    val attunementBy: String? = null,
    val artisan: Boolean = false,
    val toolAbility: Ability? = null,
) {
    val bonuses: List<Bonus> = bonuses.toList()

    init {
        require(name.isNotBlank()) { "An item has a name" }
    }

    /** What a merchant pays for it: half its cost, rounded down to the copper; null when that comes to nothing. */
    val resale: Coins? get() = cost?.let { Coins.of(it.copper / 2) }?.takeIf { it > Coins.None }

    /** This item holding [spell], which reading it casts. */
    fun holding(spell: Spell): Item = Item(name, cost, healing, attunement, bonuses, category, rarity, spell, weight, attunementBy, artisan, toolAbility)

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

    /** What sort of thing an item is: gear's sort, or a magic item's. */
    enum class Category {
        Adventuring,
        Ammunition,
        Explosive,
        Focus,
        Mount,
        Pack,
        Tack,
        Treasure,
        Vehicle,
        Armor,
        Potion,
        Ring,
        Rod,
        Scroll,
        Staff,
        Wand,
        Weapon,
        WondrousItem,
    }

    /** How rare a magic item is, or that its rarity varies with the version found. */
    enum class Rarity {
        Common,
        Uncommon,
        Rare,
        VeryRare,
        Legendary,
        Artifact,
        Varies,
    }
}
