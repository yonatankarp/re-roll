package com.yonatankarp.reroll.yaml.library

/**
 * The kinds of world plugins' entries, setting lore the same under any rule system, by content folder: the kind each
 * one's ids name.
 */
internal val WORLD_KINDS: Map<String, String> = mapOf(
    "places" to "place", "deities" to "deity", "pantheons" to "pantheon", "factions" to "faction", "npcs" to "npc",
    "peoples" to "people", "adventures" to "adventure", "eras" to "era", "events" to "event",
    "calendar-days" to "calendar-day", "phenomena" to "phenomenon", "settings" to "setting", "materials" to "material",
    "areas" to "area", "rulings" to "ruling",
)
