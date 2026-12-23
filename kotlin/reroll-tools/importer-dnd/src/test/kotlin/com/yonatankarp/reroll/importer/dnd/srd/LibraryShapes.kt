package com.yonatankarp.reroll.importer.dnd.srd

import com.yonatankarp.reroll.importer.library.LibraryEntry
import com.yonatankarp.reroll.importer.library.LibraryKind

/** The shapes a section's [text] of [kind] takes, read badly; none where it reads well. */
internal fun shapesOf(text: String, kind: LibraryKind): Set<LibraryShape> {
    val paragraphs = text.split("\n\n").drop(1).filter { it.isNotBlank() }
    val found = mutableSetOf<LibraryShape>()
    var words = 0
    for (paragraph in paragraphs) {
        words = if (plain(paragraph) && wordsOf(paragraph).size <= 4) words + 1 else 0
        if (words >= 4) found += LibraryShape.TableAsWords
    }
    if (paragraphs.any(::lowerStart)) found += LibraryShape.CutParagraph
    if (paragraphs.any { plain(it) && runIn(it) != null }) found += LibraryShape.UnmarkedRunIn
    if (kind == LibraryKind.Monster && abilitiesInterleaved(text)) found += LibraryShape.AbilitiesInterleaved
    return found
}

/** The paths of [entries] that more than one entry has. */
internal fun repeatedPaths(entries: List<LibraryEntry>): List<List<String>> =
    entries.groupingBy { it.path }.eachCount().filterValues { it > 1 }.keys.toList()

// A paragraph with no mark of its own: no heading, emphasis, table or list.
private fun plain(paragraph: String): Boolean = MARKS.none(paragraph::startsWith)

private val MARKS = listOf("#", "**", "|", "- ", "*")

// Whether a stat block's ability names come out of order, an ability row stands outside a table, or a table of
// abilities lacks some of the six or holds them out of order.
private fun abilitiesInterleaved(text: String): Boolean {
    val named = NAMED_ABILITY.findAll(text).map { it.groupValues[1] }.toList()
    if (named != named.sortedBy(ABILITIES::indexOf)) return true
    if (text.lines().any { !it.startsWith("| ") && LOOSE_ROW.containsMatchIn(it) }) return true
    return text.split(ABILITY_HEADER).drop(1).any { table ->
        table.lines().drop(2).takeWhile { it.startsWith("|") }.map { it.split("|")[1].trim() } != ABILITIES
    }
}

private val NAMED_ABILITY = Regex("""(?m)^(?:\*\*|\| )?(Str|Dex|Con|Int|Wis|Cha)\b""")
private val LOOSE_ROW = Regex("""(?:^|\s)(Str|Dex|Con|Int|Wis|Cha) \d+ [+−-]\d+ [+−-]\d+""")
