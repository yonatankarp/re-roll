package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// A book's tables looked up by a printed key rather than rolled on.

// Only keys a book looks a row up by. A plain "Name" or "Item" heads rosters and price lists too, so those need a
// telling column (below), and no rule takes any captioned table: that would draft every class, gear and NPC table.
private val lookupKey = JsRegex(
    """^(?:CR|Theme|Challenge|Character Level|Level\/CR|Trap Danger|Trap Level|Check Total|Rarity|Item Rarity|DC|Spell Level|Result|Type|Cost|Size|Deity|Activity|Monster Size|Natural Hazard|Card|Round|(?:Flame |Pool )?Color|Cell|Terrain|District|Familiarity|Pieces of Evidence|Failed Checks|Slowest Character Speed|Average Civilian Deaths\/Group|Tithe Game)$""",
    "i",
)
private val spanningLabel = JsRegex("""^[—–-].*[—–-]$""")
private val labelStart = JsRegex("""^[—–-]""")
private val xp = JsRegex("""\bXP\b""")
private val dieInLabel = JsRegex("""\b\d*d(?:\d+|%)\b""", "i")
private val dieFirst = JsRegex("""^\d*d(?:\d+|%)\b""", "i")

private fun isRollTable(table: String) = parseRollTable(table) is TableParse.Rolled

/** The page's tables looked up by a printed key, such as a Challenge Rating, a theme or a check's total, each id under [pluginId]. */
fun parseLookupsFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val title = bookTitle(html)
    val headings = headingsIn(html)
    val slug = uniqueSlugs()
    return tableTag.findAll(html).toList().mapNotNull { match ->
        val all = cellsOf(match.value)
        val header = all.firstOrNull().orEmpty()
        val after = all.drop(1)
        // A label spanning the columns, as "— Encounter Difficulty —", puts their own headings on the next row.
        val grouped = header.any { spanningLabel.test(it) }
        // When the label is over the key column too, as "— 1d100 Roll —" over a roll for each level band, the label
        // says what the key is.
        val label = if (grouped && labelStart.test(header.firstOrNull().orEmpty())) header[0] else ""
        // The key's own heading is on that row too when the label row leaves its cell empty, or labels it.
        val keyOnNextRow = grouped && (header.firstOrNull() == "" || label.isNotEmpty())
        val keyRow = if (keyOnNextRow) after.firstOrNull().orEmpty() else header
        val keyedBy = keyRow.firstOrNull().orEmpty()
        val printed = keyRow.drop(1)
        val columns = when {
            !grouped -> printed
            !keyOnNextRow -> after.firstOrNull().orEmpty().filter { it != "" }
            else -> printed.filter { it != "" }
        }
        val rows = if (grouped) after.drop(1) else after
        val keyed = lookupKey.test(keyedBy) ||
            (keyedBy == "Level" && columns.any { xp.test(it) }) ||
            (keyedBy == "Item" && ("Attune?" in columns || "Evolved Item" in columns)) ||
            (keyedBy == "Name" && "Represents" in columns) ||
            dieInLabel.test(label) ||
            // A roll with a modifier or an open end, as "2 or lower", which no die alone picks from.
            (dieFirst.test(keyedBy) && !isRollTable(match.value))
        if (!keyed || columns.isEmpty()) return@mapNotNull null
        val body = withoutFootnotes(rows, keyRow.size).filter { it.size == keyRow.size && it.firstOrNull().orEmpty().isNotEmpty() }
        if (body.isEmpty()) return@mapNotNull null
        val footnotes = footnotesOf(rows, keyRow.size)
        val before = headingBefore(headings, match.range.first)
        val name = captionOf(match.value).ifEmpty { before?.title ?: "Table" }
        val id = slug(name)
        parsed(
            id,
            mapping(
                "id" to "$pluginId:lookup/$id".text,
                "name" to name.text,
                "keyedBy" to keyedBy.text,
                "columns" to Value.Sequence(columns.map { it.text }),
                "rows" to Value.Sequence(
                    body.map { row -> mapping("key" to row[0].text, "cells" to Value.Sequence(row.drop(1).map { it.text })) },
                ),
                "footnotes".takeIf { footnotes.isNotEmpty() }?.to(Value.Sequence(footnotes.map { it.text })),
                "source" to sourceOf(title, before),
            ),
        )
    }
}
