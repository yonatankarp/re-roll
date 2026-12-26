package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The table [lines] hold as Markdown blocks: a run of named entries with a price, each followed by its description,
 * as run-in paragraphs; else its caption, the line over its first cell, as a heading, then its rows as a table.
 */
internal fun tableBlocks(lines: List<String>): List<String> {
    lineTableBlocks(lines)?.let { return it }
    val all = runsOf(lines).map { lines.slice(it) }
    // A note the text set under the table's last cell, "*Primordial includes…": a paragraph after the table.
    val noted = all.last().indexOfFirst { it.startsWith("*") }.takeIf { it > 0 }
    val note = noted?.let { all.last().drop(it).joinToString(" ") }
    val runs = if (noted == null) all else all.dropLast(1) + listOf(all.last().take(noted))
    val cells = runs.map { it.joinToString(" ") }.toMutableList()
    if (runs.count { PRICED.matches(it[0]) } * 2 >= cells.size - 1) return pricedEntries(runs)
    val first = runs.first()
    var caption: String? = null
    if (first.size >= 2 && titleCase(first[0]) && !NUMERIC.matches(first[0]) && (wordsOf(first[0]).size >= 2 || first.size > 2)) {
        caption = first[0]
        cells[0] = first.drop(1).joinToString(" ")
    } else if (first.size == 1 && titleCase(first[0]) && cells.size > 4 && (CAPTION_ALONE.any { first[0].endsWith(it) } || headerAfter(cells))) {
        caption = first[0]
        cells.removeAt(0)
    }
    val split = cells.flatMap { if (DASHES.matches(it)) it.split(" ") else listOf(it) }
    val levels = levelColumns(split)
    val tables = headedAgain(listOfNotNull(caption, levels?.label).joinToString(" ").ifEmpty { null }, levels?.rows ?: rowsOfCells(split))
    return tables.flatMapIndexed { at, (named, read) ->
        val mend = mendOf(named, read)
        // A label the text set over some columns, ruled, run on into the first of them: "——— Encounter Difficulty ——— Low".
        val ruled = read.first().firstNotNullOfOrNull { RULED_LABEL.matchEntire(it) }
        val rows = if (ruled == null) read else listOf(read.first().map { RULED_LABEL.matchEntire(it)?.groupValues?.get(2) ?: it }) + read.drop(1)
        listOfNotNull(
            (mend?.caption ?: named)?.let { "#### $it" },
            levels?.before?.takeIf { at == 0 },
            mend?.before ?: ruled?.groupValues?.get(1),
            markdownTable(mend?.rows ?: rows),
            mend?.after?.let { styled(it, statBlock = false, entry = null) },
        )
    } + listOfNotNull(note)
}

private val RULED_LABEL = Regex("""—+ (.+?) —+ (\S.*)""")

/** [rows] as a Markdown table, the first its header. */
internal fun markdownTable(rows: List<List<String>>): String {
    val lined = rows.map { row -> "| " + row.joinToString(" | ") { it.replace("|", "\\|") } + " |" }
    return (listOf(lined.first(), "|" + "---|".repeat(rows.first().size)) + lined.drop(1)).joinToString("\n")
}

// The tables of [rows] under [caption]: a row that says the header's labels again but the first starts another table,
// that first label its caption where it runs on into the header's ("Tack, Harness, and Drawn Vehicles Item"), or its
// header where it names the rows anew ("You Have the Target’s …" over "Save Modifier").
private fun headedAgain(caption: String?, rows: List<List<String>>): List<Pair<String?, List<List<String>>>> {
    val header = rows.first()
    val again = (2 until rows.size).firstOrNull { at ->
        val row = rows[at]
        header.size >= 2 && row[0].isNotEmpty() && row[0] != header[0] && header.none { NUMERIC.matches(it) } &&
            (row.drop(1) == header.drop(1) || (row[0].endsWith(" ${header[0]}") && row.all { titleCase(it) && !NUMERIC.matches(it) }))
    } ?: return listOf(caption to rows)
    val row = rows[again]
    val (next, nextHeader) = if (row[0].endsWith(" ${header[0]}")) row[0].removeSuffix(" ${header[0]}") to listOf(header[0]) + row.drop(1) else null to row
    return listOf(caption to rows.take(again)) + headedAgain(next, listOf(nextHeader) + rows.drop(again + 1))
}

// Empty cells the text set on one line, a dash each.
private val DASHES = Regex("""—(?: —)+""")

// A header of words over rows of numbers, as a class's columns by level printed apart from its table after a page are:
// a number or a dash for each of the 20 levels in each column, any words before the header (cells the page cut from
// the table's other half) a paragraph of their own; or else as many columns as the header has words; or null.
private fun levelColumns(read: List<String>): Levels? {
    // "Spell Slots per Spell Level Level": the label the text set without its rules, run on into the column's.
    val unruled = read.indexOfFirst { it.startsWith("$SLOT_LABEL ") }
    if (unruled >= 0 && read.none { SLOT_LEVELS.matches(it) }) {
        return levelColumns(read.take(unruled) + listOf("—$SLOT_LABEL—", read[unruled].removePrefix("$SLOT_LABEL ")) + read.drop(unruled + 1))
    }
    val label = read.firstNotNullOfOrNull { SLOT_LEVELS.matchEntire(it) }
    val mended = mendedClips(read.filter { !SLOT_LEVELS.matches(it) }).map { cell ->
        // A header word the page clipped with no letters left to mend it from: "antrips".
        SLOT_HEADERS.firstOrNull { lowerStart(cell) && it != cell && it.endsWith(cell) } ?: cell
    }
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
        // A header said twice is a table in halves side by side, not columns by level.
        if (heads.isEmpty() || (1..heads.size / 2).any { heads.take(it) == heads.drop(it).take(it) }) return null
        return wordColumns(heads + cells.drop(words), heads.size, clipped + cells.take(words).filter(::lowerStart))
    }
    // The spell slot levels over their columns: printed after the label ("—— 1 2 3"), or as cells of their own, the first
    // few before the numbers by level and the rest after them; a level each column after the table's other columns.
    val printed = label.groupValues[2].split(" ").filter { it.isNotEmpty() }
    val all = cells.drop(words)
    // Cells the text set between the header and the label belong to the first row, after the levels printed beside it.
    val labelAt = read.indexOfFirst { SLOT_LEVELS.matches(it) }
    val early = read.take(labelAt).count { NUMERIC.matches(it) }
    // Of the ways to read so, the one whose rows fill each level's slots from the lowest, no slot after a dash.
    val reading = (0..SLOT_LEVEL_MOST).flatMap { g -> (0..SLOT_LEVEL_MOST - g).map { g to it } }.firstNotNullOfOrNull { (g, t) ->
        if (g + t >= numbers || (numbers - g - t) % LEVELS != 0) return@firstNotNullOfOrNull null
        val tail = all.drop(early).take(g) + all.take(early) + all.drop(early + g)
        val from = printed.size + 1
        if (tail.take(g) != (from until from + g).map(Int::toString) || tail.takeLast(t) != (from + g until from + g + t).map(Int::toString)) {
            return@firstNotNullOfOrNull null
        }
        val width = (numbers - g - t) / LEVELS
        val slotLevels = if (printed.isNotEmpty()) printed.size + g + t else width - words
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

private const val SLOT_LABEL = "Spell Slots per Spell Level"

// The header words of a class's spell slot table.
private val SLOT_HEADERS = listOf("Cantrips", "Prepared Spells")

// Whether the cells after the first open with a header of words the table says again further on, a whole number of
// rows on, as a table that goes on over a page does: the first cell then a caption over it ("Damage Types").
private fun headerAfter(cells: List<String>): Boolean = (2..4).any { width ->
    val header = cells.drop(1).take(width)
    header.size == width && header.none { NUMERIC.matches(it) } &&
        (1 + 2 * width..cells.size - width step width).any { cells.subList(it, it + width) == header }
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
