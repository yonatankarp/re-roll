package com.yonatankarp.reroll.dnd.yaml

/**
 * The content folders of the kinds D&D content knows of and the rules do not read yet: rules glossaries, tables and
 * lookups, the Dungeon Master's hazards, downtime and puzzles, sidekicks' classes, and the books' other lists, each a
 * folder of a rules plugin.
 */
val UNPLAYED_FOLDERS: Set<String> = setOf(
    "tables", "lookups", "bastions", "traps", "hazards", "curses", "environmental-effects", "diseases",
    "dungeon-features", "poisons", "budgets", "rule-terms", "actions", "senses", "skills", "creature-types",
    "areas-of-effect", "weapon-properties", "weapon-masteries", "attitudes", "monster-families", "lairs",
    "downtime-activities", "lifestyles", "services", "renown-tracks", "group-patrons", "marks-of-prestige",
    "bastion-orders", "vehicle-upgrades", "supernatural-gifts", "epic-destinies", "survivor-talents",
    "circle-casting-options", "beast-shape-lists", "variant-rules", "puzzles", "sidekick-classes",
)
