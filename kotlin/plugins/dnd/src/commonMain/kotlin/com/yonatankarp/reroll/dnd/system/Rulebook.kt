package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.Shield
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.SensesOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.content.ContentId

/**
 * The run's content as the D&D rules read it: the [pregens] the player may choose from, in the order the content lists
 * them, the armour among its items, the weapons and shields among them, its monsters, every item as a merchant and a
 * pack see it, and the [classes], [species] and [backgrounds] a companion is made from, each in the content's order,
 * as the items are. Built only by [Rulebook.of].
 */
class Rulebook private constructor(
    pregens: List<Pregen>,
    armour: Map<ContentId, Armor>,
    weapons: Map<ContentId, Weapon>,
    shields: Map<ContentId, Shield>,
    monsters: Map<Monster.Id, Monster>,
    items: Map<ContentId, Item>,
    classes: List<CharacterClass>,
    species: List<Species>,
    backgrounds: List<Background>,
) : SensesOf {
    val pregens: List<Pregen> = pregens.toList()

    internal val armour: Map<ContentId, Armor> = armour.toMap()

    internal val weapons: Map<ContentId, Weapon> = weapons.toMap()

    internal val shields: Map<ContentId, Shield> = shields.toMap()

    /** The classes a hero or a companion can be made of. */
    val classes: List<CharacterClass> = classes.toList()

    /** The species a hero or a companion can be made of. */
    val species: List<Species> = species.toList()

    /** The backgrounds a hero or a companion can be made of. */
    val backgrounds: List<Background> = backgrounds.toList()

    /** Whether the content has what a hero is made from on the sheet. */
    internal val makesHeroes: Boolean = makesHeroes(classes, species, backgrounds)

    private val monsters: Map<Monster.Id, Monster> = monsters.toMap()

    private val items: Map<ContentId, Item> = items.toMap()

    /** Whether [item] is gear a character wears or wields: armour, a weapon or a shield. */
    fun isGear(item: ContentId): Boolean = item in armour || item in weapons || item in shields

    /** The armour [item] is, or null when it is no armour. */
    fun armor(item: ContentId): Armor? = armour[item]

    /** The weapon [item] is, or null when it is no weapon. */
    fun weapon(item: ContentId): Weapon? = weapons[item]

    /** The shield [item] is, or null when it is no shield. */
    fun shield(item: ContentId): Shield? = shields[item]

    /** The stat block of [monster], or null when the content has none under that id. */
    fun monster(monster: Monster.Id): Monster? = monsters[monster]

    /** What [item] is as a merchant and a pack see it, or null when the content has no item under that id. */
    fun item(item: ContentId): Item? = items[item]

    /** The class under [id], or null when the content has none. */
    fun characterClass(id: CharacterClass.Id): CharacterClass? = classes.find { it.id == id }

    /** The species under [id], or null when the content has none. */
    fun species(id: ContentId): Species? = species.find { it.id == id }

    /** The background under [id], or null when the content has none. */
    fun background(id: ContentId): Background? = backgrounds.find { it.id == id }

    /** How far [actor] sees without light: its stat block's printed senses, or the Darkvision its features give. */
    override fun sensesOf(actor: Actor): Senses = actor.senses(this)

    /** Something in the run's content that keeps the rules from playing it. */
    sealed interface Finding {
        /** No pregen to choose and no hero to make: the player could never have a character. */
        data object NoPregen : Finding

        /** Two pregens share [pregen]'s id, so a choice between them can't tell them apart. */
        data class PregenTwice(val pregen: Pregen.Id) : Finding
    }

    sealed interface Result {
        class Built internal constructor(val rulebook: Rulebook) : Result

        /** Never without a finding. */
        class Refused internal constructor(val findings: List<Finding>) : Result
    }

    companion object {
        /**
         * The rulebook, or everything wrong with the content: no pregen and nothing to make a hero from, then each
         * pregen id given again, once.
         */
        fun of(
            pregens: List<Pregen>,
            armour: Map<ContentId, Armor>,
            weapons: Map<ContentId, Weapon>,
            shields: Map<ContentId, Shield>,
            monsters: Map<Monster.Id, Monster>,
            items: Map<ContentId, Item>,
            classes: List<CharacterClass> = emptyList(),
            species: List<Species> = emptyList(),
            backgrounds: List<Background> = emptyList(),
        ): Result {
            val findings = buildList {
                if (pregens.isEmpty() && !makesHeroes(classes, species, backgrounds)) add(Finding.NoPregen)
                pregens.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach { add(Finding.PregenTwice(it)) }
            }
            if (findings.isNotEmpty()) return Result.Refused(findings)
            return Result.Built(Rulebook(pregens, armour, weapons, shields, monsters, items, classes, species, backgrounds))
        }
    }
}

/** Whether a hero can be made from [classes], [species] and [backgrounds]: a class, a species and a background with a feat. */
private fun makesHeroes(classes: List<CharacterClass>, species: List<Species>, backgrounds: List<Background>): Boolean =
    classes.isNotEmpty() && species.isNotEmpty() && backgrounds.any { it.feat != null }

/** What [item] is: the content names every item a run's rules read. */
internal fun Rulebook.itemNamed(item: ContentId): Item = checkNotNull(item(item)) { "No item $item in the content" }
