package com.yonatankarp.reroll.dnd.yaml

/** Each folder of [UNPLAYED_FOLDERS] with the kind its entries' ids carry (`tables` holds `table`). */
internal val UNPLAYED_KINDS: Map<String, String> = mapOf(
    "tables" to "table", "lookups" to "lookup", "bastions" to "bastion", "traps" to "trap", "hazards" to "hazard",
    "curses" to "curse", "diseases" to "disease", "poisons" to "poison", "budgets" to "budget",
    "monster-families" to "monster-family", "lairs" to "lair", "downtime-activities" to "downtime-activity",
    "lifestyles" to "lifestyle",
    "services" to "service", "renown-tracks" to "renown-track", "group-patrons" to "group-patron",
    "marks-of-prestige" to "mark-of-prestige", "bastion-orders" to "bastion-order",
    "vehicle-upgrades" to "vehicle-upgrade", "epic-destinies" to "epic-destiny", "survivor-talents" to "survivor-talent",
    "circle-casting-options" to "circle-casting-option", "beast-shape-lists" to "beast-shape-list",
    "variant-rules" to "variant-rule", "puzzles" to "puzzle", "sidekick-classes" to "sidekick-class",
) + GLOSSARY_KINDS.filterKeys { it != "conditions" } // the conditions' entries are read

/**
 * The content folders of the kinds D&D content knows of and the rules do not read yet: rules glossaries, tables and
 * lookups, the Dungeon Master's hazards, downtime and puzzles, sidekicks' classes, and the books' other lists, each a
 * folder of a rules plugin.
 */
val UNPLAYED_FOLDERS: Set<String> = UNPLAYED_KINDS.keys
