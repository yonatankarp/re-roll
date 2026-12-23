package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The table [lines] hold as Markdown blocks: a run of named entries with a price, each followed by its description,
 * as run-in paragraphs; else its caption, the line over its first cell, as a heading, then its rows as a table.
 */
internal fun tableBlocks(lines: List<String>): List<String> {
    val runs = runsOf(lines).map { lines.slice(it) }
    val cells = runs.map { it.joinToString(" ") }.toMutableList()
    if (cells.count { PRICED.matches(it) } * 2 >= cells.size - 1) return pricedEntries(runs)
    val first = runs.first()
    var caption: String? = null
    if (first.size >= 2 && titleCase(first[0]) && !NUMERIC.matches(first[0])) {
        caption = first[0]
        cells[0] = first.drop(1).joinToString(" ")
    } else if (first.size == 1 && titleCase(first[0]) && cells.size > 4 && CAPTION_ALONE.any { first[0].endsWith(it) }) {
        caption = first[0]
        cells.removeAt(0)
    }
    val rows = rowsOfCells(cells)
    val lined = rows.map { row -> "| " + row.joinToString(" | ") { it.replace("|", "\\|") } + " |" }
    val table = (listOf(lined.first(), "|" + "---|".repeat(rows.first().size)) + lined.drop(1)).joinToString("\n")
    return listOfNotNull(caption?.let { "#### $it" }, table)
}

// What a caption set on a line of its own ends with.
private val CAPTION_ALONE = listOf("Features", "Table")

// An entry's name with its price, a line of its own: a piece of gear, a way of living.
private val PRICED = Regex("""^[A-Z][^.]{0,60}\((?:[\d,/]+ (?:GP|SP|CP|EP|PP)|[\d,]+ GP per Day|\d+ (?:GP|SP|CP) per Day)\)$""")

// Named entries with a price, each a run-in paragraph of its description.
private fun pricedEntries(runs: List<List<String>>): List<String> {
    val out = mutableListOf<String>()
    var name: String? = null
    for (run in runs) {
        val open = name
        when {
            PRICED.matches(run[0]) -> {
                if (open != null) out += "***$open.***"
                val rest = run.drop(1).joinToString(" ")
                name = if (rest.isEmpty()) run[0] else null
                if (rest.isNotEmpty()) out += "***${run[0]}.*** $rest"
            }
            open != null -> {
                out += "***$open.*** ${run.joinToString(" ")}"
                name = null
            }
            out.isNotEmpty() -> out[out.lastIndex] += " " + run.joinToString(" ")
            else -> out += run.joinToString(" ")
        }
    }
    name?.let { out += "***$it.***" }
    return out
}
