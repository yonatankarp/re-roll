package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.importer.page.JsRegex

// The words in a section's path that tell its kind, tried in this order.
private val PATH_KINDS = listOf(
    LibraryKind.Npc to """\b(npcs?|characters?|villains?|allies|personalit\w*|patrons?|nobles?|rulers?|rivals?|cast)\b""",
    LibraryKind.Adventure to
        """\b(adventure|encounters?|quests?|hooks?|part \d|act \d|running|walkthrough|epilogue|conclusion|aftermath|development)\b""",
    LibraryKind.Location to
        """\b(locations?|areas?|maps?|towns?|cit(y|ies)|villages?|castles?|dungeons?|keeps?|regions?|islands?|manors?|towers?|temples?|ruins?|caves?|taverns?|shops?|districts?|settlements?|domains?|lands?)\b""",
    LibraryKind.Setting to
        """\b(history|lore|geography|gods?|pantheons?|calendar|factions?|peoples?|world|setting|overview|backgrounds?|cosmology|planes|realms?|cultures?|religions?|introduction|about)\b""",
    LibraryKind.Rules to
        """\b(rules?|combat|spells?|equipment|class(es)?|feats?|species|conditions?|hazards?|traps?|poisons?|tables?|abilit\w*|skills?|cover|rests?|travel|downtime|crafting|magic items?|monsters?|creatures?|errata|clarification|options?|subclass\w*|playtest)\b""",
).map { (kind, pattern) -> kind to JsRegex(pattern) }

private val readAloud = JsRegex("^> ", "m")

/**
 * A section's kind: the rule system's [systemKind] of its [body] where that names one; else the first kind whose words
 * its own heading holds, then the last three headings of its [path]; else an adventure where it holds a read-aloud
 * box; else other.
 */
fun kindOf(path: List<String>, body: String, systemKind: (String) -> LibraryKind?): LibraryKind {
    systemKind(body)?.let { return it }
    for (near in listOf(path.takeLast(1), path.takeLast(3))) {
        val text = near.joinToString(" / ").lowercase()
        PATH_KINDS.firstOrNull { (_, pattern) -> pattern.regex.containsMatchIn(text) }?.let { return it.first }
    }
    return if (readAloud.regex.containsMatchIn(body)) LibraryKind.Adventure else LibraryKind.Other
}
