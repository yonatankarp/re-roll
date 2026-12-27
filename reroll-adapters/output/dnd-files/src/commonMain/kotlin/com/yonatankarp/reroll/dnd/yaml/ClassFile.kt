package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.equipment.Armor
import com.yonatankarp.reroll.dnd.equipment.ArmorTraining
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.WeaponTraining
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

private const val HIGHEST_LEVEL = 20

// The armour a class trains with: a type of armour, or shields.
private val ARMOR_TRAINED: Map<String, Armor.Type?> = Words.armorTypes + ("shield" to null)

/**
 * A class read from its file: its name, hit die, primary abilities (one or more), saving throws, the categories of
 * weapons it trains with and the properties a martial weapon needs to count, the armour and shields it trains with,
 * the ability it casts with and the kind of Spellcasting Focus its spells may be cast with (`focus`), the tools it
 * gives, and its levels, one or more. When its picks can be changed, and a
 * spell list of its own, are not played yet.
 */
internal fun readClass(item: Yaml): Decoded<ClassEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val hitDie = required("hitDie", Values.oneOf(Words.hitDice))
    val primary = required("primaryAbilities", Values.list(Values.oneOf(Words.abilities), atLeastOne = true))
    val saves = required("savingThrows", Values.list(Values.oneOf(Words.abilities)))
    val weapons = required("weapons", Values.list(Values.oneOf(Words.weaponCategories)))
    val martial = optional(
        "martialWeaponProperties",
        Values.list(Values.oneOf(Words.weaponProperties, Words.unplayedWeaponProperties), atLeastOne = true),
    )
    val armor = required("armor", Values.list(Values.oneOf(ARMOR_TRAINED.mapValues { (_, type) -> Trained(type) })))
    val spellcasting = optional("spellcasting", SPELLCASTING)
    notPlayed("swaps")
    val tools = optional("tools", Values.list(Values.contentId)).orEmpty()
    notPlayed("spellList")
    val levels = required("levels", Values.list(CLASS_LEVEL, atLeastOne = true))
    if (id != null && name != null && hitDie != null && primary != null && saves != null && weapons != null && armor != null &&
        levels != null
    ) {
        // A limit whose every property is not played yet limits nothing the rules can tell.
        val training = WeaponTraining(weapons.toSet(), martial?.toSet()?.takeIf { it.isNotEmpty() })
        val armorTraining = ArmorTraining(armor.mapNotNull { it.type }.toSet(), shields = armor.any { it.type == null })
        ClassEntry(
            id, replaces, library, name, hitDie, primary, saves, training, armorTraining, spellcasting?.ability, tools, levels,
            spellcasting?.focus,
        )
    } else {
        null
    }
}

// How a class casts: the ability it casts with, and the kind of focus its spells may be cast with, if it names one.
private class Spellcasting(val ability: Ability, val focus: Item.Focus?)

private val SPELLCASTING: Reads<Spellcasting> = Keys.map {
    val ability = required("ability", Values.oneOf(Words.abilities))
    val focus = optional("focus", Values.oneOf(FOCUSES))
    ability?.let { Spellcasting(it, focus) }
}

// One word of a class's armour training: a type of armour, or shields where there is none.
private class Trained(val type: Armor.Type?)

/** What a level of a class gives: the features it grants, what it asks, its spell slots and its scaling numbers. */
private val CLASS_LEVEL: Reads<ClassEntry.AtLevel> = Keys.map {
    val level = required("level", Values.whole(least = 1, most = HIGHEST_LEVEL))?.let(Level::of)
    val grants = optional("grants", Values.list(Values.contentId)).orEmpty()
    val stated = statedIds(written("choices"))
    val choices = optional("choices", Values.list(CLASS_CHOICE)).orEmpty()
    val slots = optional("slots", Values.list(Values.whole(least = 0)))
        ?.let { counts -> SpellSlots.parse(counts) ?: refuse("slots", Problem.InvalidInput) }
        ?: SpellSlots.None
    val scaling = optional("scaling", SCALING).orEmpty()
    level?.let { ClassEntry.AtLevel(it, grants, choices, stated, slots, scaling) }
}

// The id of each choice a level states, played or not, in the order written.
private fun statedIds(choices: Yaml?): List<String> = when (choices) {
    is Yaml.Sequence -> choices.items.mapNotNull { choice ->
        when (choice) {
            is Yaml.Mapping -> when (val id = choice["id"]) {
                is Yaml.Text -> id.text
                null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
            }
            is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
    }
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
}
