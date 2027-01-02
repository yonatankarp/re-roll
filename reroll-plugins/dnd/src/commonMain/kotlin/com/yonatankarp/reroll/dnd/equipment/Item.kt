package com.yonatankarp.reroll.dnd.equipment

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * Something a character can carry, as a merchant and a pack see it: its [name], what it [cost]s, null for an item with
 * no price, and the Hit Points drinking it gives back, null for anything but a potion that heals. A magic item may add
 * [bonuses] to its bearer's numbers while carried at hand, and one that needs [attunement] adds them only to a bearer
 * attuned to it. Its [category] and [rarity], where its file gives them, say what it is and how rare, and change nothing
 * in play. A Spell Scroll holds the [spell] reading it casts, once, without a spell slot; null for anything else. Its
 * [weight] in pounds, who may attune to it ([attunementBy]), as its file writes it, and whether a tool is one of the
 * Artisan's Tools ([artisan]) are kept to be read, and play nothing yet; each null or false where none is written.
 * One that needs attunement [attunedBy] some creatures only gives its benefits to them; null when anyone may attune.
 * A tool's [toolAbility] is the ability a check made with it uses; null for anything else. A light, as a torch or a
 * lantern, [sheds] its Bright and Dim Light round its bearer while it burns in hand; null for anything else. One that
 * burns a [fuel], as a lamp burns Oil, is lit only with a flask of it; one that burns itself, as a torch, burns for
 * [burnsFor] hours and is used up; a light has one or the other, and anything else neither. One that [kindles], as a
 * Tinderbox, lights a light. A Spellcasting Focus is one of a [focus] kind, which the classes using that kind cast
 * with in place of their spells' Material components that have no cost; a [componentPouch] holds those components for
 * any spellcaster. A charged magic item, as a Wand of Magic Missiles, has [charges], each copy its own, spent to cast
 * its [spell]; null for anything else. A vial or flask is [thrown] at a creature, as Acid; null for anything else.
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
    val attunedBy: AttunedBy? = null,
    val toolAbility: Ability? = null,
    val sheds: Glow.Shining? = null,
    val fuel: Fuel? = null,
    val kindles: Boolean = false,
    val burnsFor: Int? = null,
    val focus: Focus? = null,
    val componentPouch: Boolean = false,
    val charges: Charges? = null,
    val thrown: Thrown? = null,
) {
    val bonuses: List<Bonus> = bonuses.toList()

    init {
        require(name.isNotBlank()) { "An item has a name" }
        require(sheds == null || (fuel == null) != (burnsFor == null)) { "A light burns either fuel or itself" }
        require(sheds != null || (fuel == null && burnsFor == null)) { "Only a light burns" }
        require(burnsFor == null || burnsFor >= 1) { "A light that burns itself burns an hour or more, not $burnsFor" }
    }

    /** What a merchant pays for it: half its cost, rounded down to the copper; null when that comes to nothing. */
    val resale: Coins? get() = cost?.let { Coins.of(it.copper / 2) }?.takeIf { it > Coins.None }

    /** This item holding [spell], which reading it casts. */
    fun holding(spell: Spell): Item =
        Item(
            name, cost, healing, attunement, bonuses, category, rarity, spell, weight, attunementBy, artisan, attunedBy,
            toolAbility, sheds, fuel, kindles, burnsFor, focus, componentPouch, charges, thrown,
        )

    /** What it adds to [to], each of its bonuses to it together; 0 for none. */
    fun bonusTo(to: Bonus.To): Int = bonuses.filter { it.to == to }.sumOf { it.amount }

    /** The hours of burning a light has when lit: a flask of its fuel's, or its own; null for anything else. */
    val burnHours: Int? get() = fuel?.hours ?: burnsFor

    /**
     * A vial or flask thrown with the action at one creature its thrower sees within [feet], as Acid, and used up: the
     * creature makes a [save] against [dc], worked out from the thrower, taking [damage] on a failure and none on a
     * success. Where [creatureTypes] are named, as Holy Water's Fiends and Undead, only a creature of one is thrown at.
     */
    class Thrown(val save: Ability, val dc: Formula, val damage: Damage, val feet: Int, creatureTypes: Set<CreatureType>) {
        val creatureTypes: Set<CreatureType> = creatureTypes.toSet()

        init {
            require(feet >= 1) { "A flask is thrown at least 1 foot, not $feet" }
        }
    }

    /** The [item] a light burns, a flask of which lasts it [hours]. */
    data class Fuel(val item: ContentId, val hours: Int) {
        init {
            require(hours >= 1) { "A flask of fuel burns an hour or more, not $hours" }
        }
    }

    /**
     * A charged item's charges: [most] of them, one spent to cast its spell, each copy regaining [regained] of those
     * spent at dawn, and, where its [lastCharge] [LastCharge.Destroys] it, a d20 rolled as its last is spent, a 1
     * destroying it, as a Wand of Magic Missiles'.
     */
    class Charges(val most: Int, val regained: Amount, val lastCharge: LastCharge) {
        init {
            require(most >= 1) { "A charged item holds at least one charge, not $most" }
        }

        /** What spending an item's last charge does. */
        enum class LastCharge { Nothing, Destroys }
    }

    /** An [amount] a magic item adds [to] one of its bearer's numbers. */
    data class Bonus(val to: To, val amount: Int) {
        init {
            require(amount >= 1) { "A bonus adds at least 1, not $amount" }
        }

        /** What a bonus adds to. */
        enum class To { ArmorClass, SavingThrows }
    }

    /**
     * Who may attune to a magic item: a member of one of the [classes], one of the [species], or a creature already
     * attuned to one of the items [attunedTo] (or a version of it), each by its name within its content. A requirement
     * none of these says, as an alignment or being a spellcaster, is met by no one.
     */
    data class AttunedBy(val classes: Set<String>, val species: Set<String>, val attunedTo: Set<ContentId>) {
        companion object {
            /** A requirement the rules cannot check: no one meets it. */
            val NoOne = AttunedBy(emptySet(), emptySet(), emptySet())
        }
    }

    /**
     * The kind of Spellcasting Focus an item is, which a class names as the one its spells may be cast with: an Arcane
     * Focus, a Druidic Focus, a Holy Symbol, or a Musical Instrument.
     */
    enum class Focus { Arcane, Druidic, Holy, Instrument }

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
