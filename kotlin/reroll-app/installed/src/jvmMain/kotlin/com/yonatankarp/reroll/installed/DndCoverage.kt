package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.yaml.library.CoverageSystem

/** The edition a D&D book plays when its manifest names none: the 2024 rules. */
private const val PLAYED_EDITION = "2024"

/**
 * The kinds of D&D's lore, text a book prints whose names are common words (Light, Slow, Adventure): the rules
 * glossary, curses, downtime, the options a story grants, variant rules, puzzles, sidekicks' classes, monster families
 * and lairs.
 */
private val LORE = setOf(
    "rule-term", "condition", "action", "sense", "skill", "creature-type", "area-of-effect", "weapon-property",
    "weapon-mastery", "attitude", "curse", "downtime-activity", "lifestyle", "service", "renown-track", "group-patron",
    "mark-of-prestige", "bastion-order", "vehicle-upgrade", "supernatural-gift", "epic-destiny", "survivor-talent",
    "circle-casting-option", "beast-shape-list", "variant-rule", "puzzle", "sidekick-class", "monster-family", "lair",
)

/**
 * The condition and weapon properties D&D content writes beside the rules' closed sets: exhaustion, which the rules
 * play as a level of its own rather than a condition, and the heavy, loading and range properties, which the equipment
 * reader knows of and does not play yet. Each still names its glossary entity.
 */
private val WRITTEN_CONDITIONS = listOf("exhaustion")
private val WRITTEN_PROPERTIES = listOf("heavy", "loading", "range")

private val CAPITAL = Regex("(?<=.)[A-Z]")

// A value the rules play as the name in its entity's id: TwoHanded is weapon-property/two-handed.
private fun nameOf(value: Enum<*>): String = value.name.replace(CAPITAL) { "-${it.value}" }.lowercase()

/**
 * What library coverage needs of D&D: a book plays the edition its manifest writes, else 2024's rules; its lore; and
 * the conditions, skills, creature types, weapon properties and masteries the rules play or the content writes, each
 * of which names its glossary entity.
 */
val dndCoverage: CoverageSystem = CoverageSystem(
    id = InstalledDnd.definition.id.value,
    edition = { it ?: PLAYED_EDITION },
    lore = LORE,
    played = listOf(
        "condition" to Condition.entries.map(::nameOf) + WRITTEN_CONDITIONS,
        "skill" to Skill.entries.map(::nameOf),
        "creature-type" to CreatureType.entries.map(::nameOf),
        "weapon-property" to (Weapon.Property.entries.map(::nameOf) + WRITTEN_PROPERTIES).sorted(),
        "weapon-mastery" to Weapon.Mastery.entries.map(::nameOf),
    ),
)
