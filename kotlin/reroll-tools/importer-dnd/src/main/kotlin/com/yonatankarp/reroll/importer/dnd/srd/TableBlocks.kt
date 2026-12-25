package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The table [lines] hold as Markdown blocks: a run of named entries with a price, each followed by its description,
 * as run-in paragraphs; else its caption, the line over its first cell, as a heading, then its rows as a table.
 */
internal fun tableBlocks(lines: List<String>): List<String> {
    lineTableBlocks(lines)?.let { return it }
    val runs = runsOf(lines).map { lines.slice(it) }
    val cells = runs.map { it.joinToString(" ") }.toMutableList()
    if (cells.count { PRICED.matches(it) } * 2 >= cells.size - 1) return pricedEntries(runs)
    val first = runs.first()
    var caption: String? = null
    if (first.size >= 2 && titleCase(first[0]) && !NUMERIC.matches(first[0]) && (wordsOf(first[0]).size >= 2 || first.size > 2)) {
        caption = first[0]
        cells[0] = first.drop(1).joinToString(" ")
    } else if (first.size == 1 && titleCase(first[0]) && cells.size > 4 && CAPTION_ALONE.any { first[0].endsWith(it) }) {
        caption = first[0]
        cells.removeAt(0)
    }
    val split = cells.flatMap { if (DASHES.matches(it)) it.split(" ") else listOf(it) }
    val levels = levelColumns(split)
    val rows = levels?.rows ?: rowsOfCells(split)
    val lined = rows.map { row -> "| " + row.joinToString(" | ") { it.replace("|", "\\|") } + " |" }
    val table = (listOf(lined.first(), "|" + "---|".repeat(rows.first().size)) + lined.drop(1)).joinToString("\n")
    return listOfNotNull((caption ?: levels?.label)?.let { "#### $it" }, levels?.before, table)
}

// Empty cells the text set on one line, a dash each.
private val DASHES = Regex("""—(?: —)+""")

// A header of words over rows of numbers, as a class's columns by level printed apart from its table after a page are:
// a number or a dash for each of the 20 levels in each column, any words before the header (cells the page cut from
// the table's other half) a paragraph of their own; or else as many columns as the header has words; or null.
private fun levelColumns(read: List<String>): Levels? {
    val label = read.firstNotNullOfOrNull { SLOT_LEVELS.matchEntire(it) }
    val mended = mendedClips(read.filter { !SLOT_LEVELS.matches(it) })
    val first = mended.indexOfFirst { NUMERIC.matches(it) }
    if (first < 1) return null
    // Words the page clipped from the table's other half, set among the numbers: "wledge", "apon Mastery".
    val clipped = mended.drop(first).filter { !NUMERIC.matches(it) }
    if (clipped.any { !lowerStart(it) }) return null
    val cells = mended.take(first) + mended.drop(first).filter { NUMERIC.matches(it) }
    val words = first
    val numbers = cells.size - words
    if (label == null) {
        // Without a label over them, a header word the page clipped ("apon Mastery") is cut from the other half too.
        val heads = cells.take(words).filter { !lowerStart(it) }
        if (heads.isEmpty()) return null
        return wordColumns(heads + cells.drop(words), heads.size, clipped + cells.take(words).filter(::lowerStart))
    }
    // The spell slot levels over their columns: printed after the label ("—— 1 2 3"), or as cells of their own, the first
    // few before the numbers by level and the rest after them; a level each column after the table's other columns.
    val printed = label.groupValues[2].split(" ").filter { it.isNotEmpty() }
    val tail = cells.drop(words)
    // Of the ways to read so, the one whose rows fill each level's slots from the lowest, no slot after a dash.
    val reading = (0..SLOT_LEVEL_MOST).flatMap { g -> (0..SLOT_LEVEL_MOST - g).map { g to it } }.firstNotNullOfOrNull { (g, t) ->
        if (g + t >= numbers || (numbers - g - t) % LEVELS != 0) return@firstNotNullOfOrNull null
        if (tail.take(g) != (1..g).map(Int::toString) || tail.takeLast(t) != (g + 1..g + t).map(Int::toString)) return@firstNotNullOfOrNull null
        val width = (numbers - g - t) / LEVELS
        val slotLevels = if (printed.isNotEmpty()) printed.size else width - words
        val rows = tail.drop(g).dropLast(t).chunked(width)
        val filled = rows.all { row -> row.takeLast(slotLevels).zipWithNext().none { (a, b) -> a == "—" && b != "—" } }
        if (slotLevels in 1 until width && filled) Triple(width, slotLevels, rows) else null
    } ?: return null
    val (width, slotLevels, rows) = reading
    val columns = width - slotLevels
    val header = List(maxOf(0, columns - words)) { "" } + cells.take(words).takeLast(columns) + (1..slotLevels).map(Int::toString)
    val before = (cells.take(maxOf(0, words - columns)) + clipped).joinToString(" ").takeIf { it.isNotEmpty() }
    return Levels(before, label.groupValues[1], listOf(header) + rows)
}

// The rows of [cells], [words] header words over numbers: 20 rows a column where they fill so, else a column a word.
private fun wordColumns(cells: List<String>, words: Int, clipped: List<String>): Levels? {
    val numbers = cells.size - words
    val width = (words downTo 1).firstOrNull { numbers == LEVELS * it }
        ?: words.takeIf { numbers % it == 0 && numbers / it >= 3 }
        ?: return null
    val before = (cells.take(words - width) + clipped).joinToString(" ").takeIf { it.isNotEmpty() }
    return Levels(before, null, listOf(cells.subList(words - width, words)) + cells.drop(words).chunked(width))
}

// A class's columns by level: any cut words before them, their label, and their rows, the header first.
private class Levels(val before: String?, val label: String?, val rows: List<List<String>>)

// Cells the page clipped and the text set apart, "Ca" and "antrips", made one: a cell starting in lower case joins the
// one before, a letter both share said once.
private fun mendedClips(cells: List<String>): List<String> {
    val out = mutableListOf<String>()
    for (cell in cells) {
        val last = out.lastOrNull()
        if (last != null && lowerStart(cell) && !NUMERIC.matches(last) && wordsOf(last).size == 1 && last.length <= 3) {
            out[out.lastIndex] = if (last.last() == cell.first()) last + cell.drop(1) else last + cell
        } else {
            out += cell
        }
    }
    return out
}

private const val LEVELS = 20

// The highest spell slot level.
private const val SLOT_LEVEL_MOST = 9

/** The label over a class's spell slot columns, and the levels it may have printed after it. */
internal val SLOT_LEVELS = Regex("""—+(Spell Slots per Spell Level)—+ ?((?:\d )*\d)?""")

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
