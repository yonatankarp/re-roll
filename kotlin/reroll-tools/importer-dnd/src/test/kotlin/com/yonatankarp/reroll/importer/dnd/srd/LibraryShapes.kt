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
    if (paragraphs.any { !it.startsWith("#") && !it.startsWith("|") && GLUED_ACTION.containsMatchIn(it) }) found += LibraryShape.GluedAction
    if (paragraphs.zipWithNext().any { (a, b) -> ROLL_AT_END.containsMatchIn(a) && TYPE_AT_START.containsMatchIn(b) }) found += LibraryShape.SplitDamage
    if (paragraphs.any { !it.startsWith("*") && ITEM_KIND.containsMatchIn(it) }) found += LibraryShape.SwallowedEntry
    if (cutSpellLine(paragraphs)) found += LibraryShape.CutSpellLine
    if (EMPTY_ITEM.containsMatchIn(text)) found += LibraryShape.EmptyListItem
    val tables = paragraphs.filter { it.startsWith("|") }.map(::rowsOf)
    if (paragraphs.any { plain(it) && ROLL_ROW.containsMatchIn(it) } || tables.any { it.first().size == 1 && ROLL.matches(it.first()[0]) }) {
        found += LibraryShape.RollAsProse
    }
    if (tables.any(::scrambled) || paragraphs.any { plain(it) && CLASS_ROWS.containsMatchIn(it) }) found += LibraryShape.ScrambledTable
    return found
}

// Whether a plain paragraph stands between two of a spell's labelled lines, or a label starts a paragraph unmarked.
private fun cutSpellLine(paragraphs: List<String>): Boolean =
    paragraphs.windowed(3).any { (a, b, c) -> SPELL_LINE.containsMatchIn(a) && plain(b) && SPELL_LINE.containsMatchIn(c) } ||
        paragraphs.any { BARE_SPELL_LINE.containsMatchIn(it) }

private const val DAMAGE_TYPES = "Acid|Bludgeoning|Cold|Fire|Force|Lightning|Necrotic|Piercing|Poison|Psychic|Radiant|Slashing|Thunder"
private val GLUED_ACTION = Regex("""[.)] [A-Z][\w’'-]*(?: [A-Z][\w’'-]*){0,4} \((?:Recharge [^)]*|\d+/Day[^)]*|Cost: [^)]*)\)\. """)
private val ROLL_AT_END = Regex("""(\d+ \(\d+d\d+(?: [+−-] \d+)?\)|\d+d\d+(?: [+−-] \d+)?| plus)$""")
private val TYPE_AT_START = Regex("""^($DAMAGE_TYPES) damage\b""")
private val ITEM_KIND = Regex(
    """(?:^|\| |\. |[a-z] )[A-Z][\w’', +-]{2,40}? (?:Armor|Weapon|Wondrous Item|Potion|Ring|Rod|Scroll|Staff|Wand)(?: \([^)]*\))?, """ +
        "(?:Common|Uncommon|Rare|Very Rare|Legendary|Artifact|Rarity Varies)\\b",
)
private val SPELL_LINE = Regex("""^\*\*(Casting Time|Range|Components?|Duration|Trigger):\*\*""")
private val BARE_SPELL_LINE = Regex("""^(Casting Time|Range|Components?|Duration|Trigger): """)
private val EMPTY_ITEM = Regex("""(?m)^- *$""")

// The rows of a Markdown table, each its cells, the rule under the header left out.
private fun rowsOf(table: String): List<List<String>> =
    table.trim().lines().filter { !it.startsWith("|---") }.map { row -> row.trim().removeSurrounding("|").split(" | ").map(String::trim) }

// A table whose last row is short where every other is whole; a header cell empty, cut at its start, of several column
// labels cut short or run together, holding a row's values or a sentence; the header said again in a row; or one
// column of numbers under a label.
private fun scrambled(rows: List<List<String>>): Boolean {
    val (header, body) = rows.first() to rows.drop(1)
    val short = rows.size >= 3 && rows.last().last().isEmpty() && rows.dropLast(1).all { it.last().isNotEmpty() }
    val badHeader = header.any { cell ->
        cell.isEmpty() || cell.first().isLowerCase() || ABBREVIATIONS_RUN.matches(cell) || RUN_ON_LABEL.matches(cell) ||
            wordsOf(cell).let { words -> words.size >= PROSE_HEADER_WORDS || (words.size >= 3 && words.any { VALUE.matches(it) && !DIE.matches(it) }) }
    }
    val saidAgain = body.any { row -> row.count { it.isNotEmpty() && it in header && !VALUE.matches(it) } >= 2 }
    val runOnRow = body.any { row -> row.any(RUN_ON_LABEL::matches) }
    val numbers = header.size == 1 && body.isNotEmpty() && !VALUE.matches(header[0]) && body.all { VALUE.matches(it[0]) }
    return short || badHeader || saidAgain || runOnRow || numbers
}

// A label the text ran on into another: "Proficiency Level Bonus Class Features", "… Improvement Class Features".
private val RUN_ON_LABEL = Regex("""(?:.*Proficiency Level Bonus.*|.+ Class Features)""")

// A die a header names: "1d100 (13-Card Deck)".
private val DIE = Regex("""\d*d\d+""")

// A value: a number, a range, a die or a dash.
private val VALUE = Regex("""[+−-]?\d[\d,./–×d ]*\S*|—""")

// A class's features table set as a paragraph: five or more levels each with its bonus.
private val CLASS_ROWS = Regex("""(?:\b\d{1,2} \+\d\b.*){5}""")

private const val PROSE_HEADER_WORDS = 12

private val ROLL = Regex("""\d{2}(?:–\d{2})?""")
private val ROLL_ROW = Regex("""^\d{2}(?:–\d{2})? [A-Z]""")
private val ABBREVIATIONS_RUN = Regex("""[A-Z][a-z]{1,3}\.(?: [A-Z][a-z]{1,3}\.)+""")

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
