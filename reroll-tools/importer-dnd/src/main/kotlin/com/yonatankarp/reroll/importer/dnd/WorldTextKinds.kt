package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_KINDS

/** Monster families and lairs, text kinds like the glossary's: content folder to id kind. */
private val MONSTER_TEXT_KINDS = mapOf("monster-families" to "monster-family", "lairs" to "lair")

/** What a book describes beside its rules, each the glossary's shape: environmental effects, diseases, curses and dungeon features. */
private val ENVIRONMENT_KINDS = mapOf(
    "environmental-effects" to "environmental-effect", "diseases" to "disease", "curses" to "curse",
    "dungeon-features" to "dungeon-feature",
)

/** Downtime: activities, lifestyles, services, renown, patrons, marks of prestige, Bastion orders and vehicle upgrades. */
private val DOWNTIME_KINDS = mapOf(
    "downtime-activities" to "downtime-activity", "lifestyles" to "lifestyle", "services" to "service",
    "renown-tracks" to "renown-track", "group-patrons" to "group-patron", "marks-of-prestige" to "mark-of-prestige",
    "bastion-orders" to "bastion-order", "vehicle-upgrades" to "vehicle-upgrade",
)

/** A character's options: gifts, destinies, talents, circle casting, beast shapes and variant rules, each only its text here. */
private val OPTION_KINDS = mapOf(
    "supernatural-gifts" to "supernatural-gift", "epic-destinies" to "epic-destiny",
    "survivor-talents" to "survivor-talent", "circle-casting-options" to "circle-casting-option",
    "beast-shape-lists" to "beast-shape-list", "variant-rules" to "variant-rule",
)

/** The text kinds the world step drafts like lore, by id kind: the rules glossary's, monster families and lairs, and the rest, each to its folder. */
internal val WORLD_TEXT_KINDS: Map<String, String> =
    (GLOSSARY_KINDS + MONSTER_TEXT_KINDS + ENVIRONMENT_KINDS + DOWNTIME_KINDS + OPTION_KINDS).entries.associate { (folder, kind) -> kind to folder }

/** The kinds a book's `kinds.json` names its sections by: the environment's, downtime's and options'. */
internal val SHOWN_KINDS: Set<String> = (ENVIRONMENT_KINDS.values + DOWNTIME_KINDS.values + OPTION_KINDS.values).toSet()
