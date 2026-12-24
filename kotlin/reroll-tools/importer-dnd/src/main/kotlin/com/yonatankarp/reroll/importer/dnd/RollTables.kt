package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.value.numberText

// A book's tables rolled on: a die in the first column, every result covered once.

private val dashes = JsRegex("[–—−-]", "g")
private val space = JsRegex("""\s""", "g")
private val tableEnd = JsRegex("""<\/table>$""")
private val firstRow = JsRegex("""^[\s\S]*?<\/tr>""")

/** A row of a table rolled on: the results from [min] to [max], and the row's other cells. */
internal data class RollRow(val min: Double, val max: Double, val cells: List<String>)

/** A table read as one rolled on: its [die], its other columns and its rows, or the [problem] that stops it. */
internal sealed interface TableParse {
    data class Rolled(val die: String, val columns: List<String>, val rows: List<RollRow>) : TableParse
    data class Problem(val problem: String) : TableParse
}

private val dieHeading = JsRegex("""^(\d*)d(\d+|%)$""", "i")
private val rollRange = JsRegex("""^(\d+)(?:-(\d+))?$""")
private val startsWithDigit = JsRegex("""^\d""")

/** [table] as a table rolled on, its first column a die roll with every result covered once; null where it is none. */
internal fun parseRollTable(table: String): TableParse? {
    val rows = cellsOf(table)
    val header = rows.firstOrNull().orEmpty()
    // Footnotes under the table are short rows with no roll.
    val body = rows.drop(1).toMutableList()
    while (body.isNotEmpty() && body.last().size < header.size && !startsWithDigit.test(body.last().firstOrNull().orEmpty())) {
        body.removeAt(body.lastIndex)
    }
    val die = dieHeading.find(space.replace(header.firstOrNull().orEmpty(), "")) ?: return null
    val count = jsNumber(die.groupValues[1]).takeIf { it != 0.0 && !it.isNaN() } ?: 1.0
    val sides = if (die.groupValues[2] == "%") 100.0 else jsNumber(die.groupValues[2])
    val read = mutableListOf<RollRow>()
    for (row in body) {
        if (row.size != header.size) return TableParse.Problem("ragged row")
        val range = rollRange.find(space.replace(dashes.replace(row.firstOrNull().orEmpty(), "-"), ""))
            ?: return TableParse.Problem("row without a roll")
        fun edge(text: String): Double = jsNumber(text).let { if (sides == 100.0 && it == 0.0) 100.0 else it }
        val low = range.groupValues[1]
        read += RollRow(edge(low), edge(range.groups[2] ?: low), row.drop(1))
    }
    if (read.isEmpty()) return TableParse.Problem("no rows")
    var next = count
    for (row in read) {
        if (row.min != next || row.max < row.min) return TableParse.Problem("gap or overlap")
        next = row.max + 1
    }
    if (next != count * sides + 1) return TableParse.Problem("doesn't reach the die's top")
    return TableParse.Rolled("${if (count == 1.0) "" else numberText(count)}d${numberText(sides)}", header.drop(1), read)
}

/** The page's tables rolled on, each id under [pluginId]; a table printed in halves side by side is read as one. */
fun parseTablesFromHtml(html: String, pluginId: String): List<ParsedEntry> {
    val title = bookTitle(html)
    val headings = headingsIn(html)
    val slug = uniqueSlugs()
    val tables = tableTag.findAll(html).toList()
    fun problemOf(table: String) = (parseRollTable(table) as? TableParse.Problem)?.problem
    fun headOf(table: String) = rowsOf(table).firstOrNull().orEmpty().joinToString("|")
    val result = mutableListOf<ParsedEntry>()
    var at = 0
    while (at < tables.size) {
        val match = tables[at]
        var table = match.value
        // A long table can be printed in halves side by side, each half under the same heading row.
        while (true) {
            val next = tables.getOrNull(at + 1)?.value ?: break
            if (problemOf(table) != "doesn't reach the die's top" || headOf(next) != headOf(table)) break
            table = tableEnd.replace(table, "") + firstRow.replace(next, "")
            at += 1
        }
        at += 1
        val rolled = parseRollTable(table) as? TableParse.Rolled ?: continue
        val before = headingBefore(headings, match.range.first)
        val caption = captionOf(table)
        val name = if (caption == "") before?.title ?: "Table" else caption
        val id = slug(name)
        result += parsed(
            id,
            mapping(
                "id" to "$pluginId:table/$id".text,
                "name" to name.text,
                "die" to rolled.die.text,
                "columns" to Value.Sequence(rolled.columns.mapIndexed { index, column -> column.ifEmpty { "Column ${index + 1}" }.text }),
                "rows" to Value.Sequence(
                    rolled.rows.map { row ->
                        mapping("min" to row.min.number, "max" to row.max.number, "cells" to Value.Sequence(row.cells.map { it.text }))
                    },
                ),
                "source" to sourceOf(title, before),
            ),
        )
    }
    return result
}
