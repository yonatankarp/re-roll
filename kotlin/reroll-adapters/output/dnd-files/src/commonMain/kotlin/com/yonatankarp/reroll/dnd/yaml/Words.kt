package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Reads

/** The words the content writes for the rules' closed sets, each set in the order the content lists it. */
internal object Words {
    val abilities: Map<String, Ability> = mapOf(
        "str" to Ability.Strength,
        "dex" to Ability.Dexterity,
        "con" to Ability.Constitution,
        "int" to Ability.Intelligence,
        "wis" to Ability.Wisdom,
        "cha" to Ability.Charisma,
    )

    val skills: Map<String, Skill> = Skill.entries.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

    val damageTypes: Map<String, DamageType> = DamageType.entries.associateBy { it.name.lowercase() }

    val conditions: Map<String, Condition> = Condition.entries.associateBy { it.name.lowercase() }

    val spellSchools: List<String> = listOf(
        "abjuration", "conjuration", "divination", "enchantment", "evocation", "illusion", "necromancy", "transmutation",
    )

    /** The sizes of a creature, smallest first. */
    val sizes: List<String> = listOf("tiny", "small", "medium", "large", "huge", "gargantuan")

    /** Each size by the word written for it. */
    val sizeOf: Map<String, Size> = sizes.zip(Size.entries).toMap()

    /** The sizes the rules do not play whole yet: space, moving through and dragging treat them as Medium. */
    val unplayedSizes: Set<String> = setOf("tiny", "huge", "gargantuan")

    val creatureTypes: Map<String, Monster.CreatureType> = Monster.CreatureType.entries.associateBy { it.name.lowercase() }

    val hitDice: Map<String, CharacterClass.HitDie> = CharacterClass.HitDie.entries.associateBy { it.name.lowercase() }

    val weaponCategories: Map<String, Weapon.Category> = Weapon.Category.entries.associateBy { it.name.lowercase() }

    val weaponProperties: Map<String, Weapon.Property> =
        Weapon.Property.entries.associateBy { it.name.replaceFirstChar(Char::lowercaseChar) }

    /** The weapon properties the content knows of and the rules do not play yet. */
    val unplayedWeaponProperties: Set<String> = setOf("loading", "range")

    val masteries: Map<String, Weapon.Mastery> = Weapon.Mastery.entries.associateBy { it.name.lowercase() }

    val armorTypes: Map<String, Armor.Type> = Armor.Type.entries.associateBy { it.name.lowercase() }
}

/** This read, keeping what it reads, besides telling a value written as one of [words] as not played yet. */
internal fun <T> Reads<T>.toldFor(words: Set<String>): Reads<T> = { value, at, found ->
    this(value, at, found)?.also { if (value is Yaml.Text && value.text in words) found.notPlayed += NotPlayedYet(at, value.text) }
}
