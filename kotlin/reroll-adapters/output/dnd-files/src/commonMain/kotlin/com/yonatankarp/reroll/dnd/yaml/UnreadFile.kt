package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * An entry of a [folder] of [UNPLAYED_FOLDERS], held to its kind's shape and kept by its id: a table, a lookup, a
 * Bastion's facility or event, a trap or hazard, a poison, an encounter budget, a puzzle, a sidekick's class, a
 * character option a story grants, a monster family with its members or a lair with its owners, or any other of a
 * glossary's shape.
 */
internal fun readUnread(folder: String, item: Yaml): Decoded<DndEntry> = when (folder) {
    "tables" -> readTable(item)
    "lookups" -> readLookup(item)
    "bastions" -> readBastion(item)
    "traps", "hazards" -> readDanger(item)
    "poisons" -> readPoison(item)
    "budgets" -> readBudget(item)
    "puzzles" -> readPuzzle(item)
    "sidekick-classes" -> readSidekickClass(item)
    "epic-destinies", "survivor-talents", "circle-casting-options", "beast-shape-lists" -> readSupernaturalGift(item)
    "monster-families" -> readGlossaryEntry(item, "members")
    "lairs" -> readGlossaryEntry(item, "owners")
    // The rules glossary, curses, downtime and variant rules: a glossary's shape.
    else -> readGlossaryEntry(item)
}

/** Each folder of [UNPLAYED_FOLDERS] as a kind no rule reads, its entries held to their shape. */
val UNREAD_KINDS: Map<String, UnreadKind> =
    UNPLAYED_KINDS.mapValues { (folder, kind) -> UnreadKind(kind) { readUnread(folder, it) } }
