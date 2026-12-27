package com.yonatankarp.reroll.importer.dnd.srd

/** A cell that holds a number, a roll, a price, a weight or a dash, rather than words. */
internal val NUMERIC = Regex("""(?U)^([+−-]?[\d,./–]+\b.*|—|\d+d\d+.*|[\d,]+ (GP|SP|CP|lb\.).*|\d.*)$""")

/**
 * The rows of a table from its [cells], read row by row, its header first: a table of rolls by its ranges; halves set
 * side by side, the left's rows then the right's; rows cut at a first column that counts up (levels, rolls); or else
 * as many columns as best fit the kinds of their cells, numbers under numbers and words under words. A header said
 * again over a page is left out.
 */
internal fun rowsOfCells(read: List<String>, mended: Boolean = true): List<List<String>> {
    val cells = withoutHeaderAgain(halfHeaderSplit(read.flatMap(::headerCells)))
    val rows = rolledEntries(cells) ?: sideBySide(cells) ?: byKinds(cells) ?: byCounts(cells) ?: cells.chunked(columnsOf(cells))
    val width = rows.first().size
    // A header the table says again, where it goes on over a page, is said once.
    val once = rows.filterIndexed { at, row -> at == 0 || row != rows.first() }.map { it + List(width - it.size) { "" } }
    return if (mended) lastRowSplit(headerAfter(labelInRows(once))) else once
}

// The cells of one cell the text ran together: column labels each a word cut short ("Dex. Con. Int."), or a class
// table's two-line label set around the one beside it ("Proficiency", "Level Bonus": "Level", "Proficiency Bonus").
private fun headerCells(cell: String): List<String> = when {
    ABBREVIATIONS.matches(cell) -> cell.split(" ")
    cell.startsWith(AROUND_LEVEL) -> listOf("Level", "Proficiency Bonus") + headerCells(cell.removePrefix(AROUND_LEVEL).trim()).filter { it.isNotEmpty() }
    // "Proficiency Bonus Class Features", two labels on one line.
    cell.endsWith(" $CLASS_FEATURES") && titleCase(cell) -> listOf(cell.removeSuffix(" $CLASS_FEATURES"), CLASS_FEATURES)
    else -> listOf(cell)
}

// A table in halves side by side whose left half's labels the text set on one line, "AC Substance" before "AC" and
// "Substance": that line split into its labels.
private fun halfHeaderSplit(cells: List<String>): List<String> {
    val width = (2..3).firstOrNull { cells.size > it && cells.drop(1).take(it).joinToString(" ") == cells[0] } ?: return cells
    return cells.drop(1).take(width) + cells.drop(1)
}

private const val AROUND_LEVEL = "Proficiency Level Bonus"
private const val CLASS_FEATURES = "Class Features"

// A header cell the text ran on into a row's cell under it, "Ability Score Improvement Class Features": back over its column.
private fun labelInRows(rows: List<List<String>>): List<List<String>> {
    val column = rows.first().indexOf("")
    val at = rows.indexOfFirst { row -> column >= 0 && row[column].endsWith(" $CLASS_FEATURES") }
    if (at < 1) return rows
    return rows.mapIndexed { n, row ->
        when (n) {
            0 -> row.toMutableList().apply { set(column, CLASS_FEATURES) }
            at -> row.toMutableList().apply { set(column, row[column].removeSuffix(" $CLASS_FEATURES")) }
            else -> row
        }
    }
}

// A header the text set after the table's rows, where the header is short of them: "Class Features", "Bardic Die".
private fun headerAfter(rows: List<List<String>>): List<List<String>> {
    val header = rows.first()
    val missing = header.takeLastWhile { it.isEmpty() }.size
    val named = rows.last().takeWhile { it.isNotEmpty() }
    if (missing == 0 || rows.size < 3 || named.size != missing || rows.last().drop(missing).any { it.isNotEmpty() }) return rows
    if (named.any { NUMERIC.matches(it) || !titleCase(it) }) return rows
    return listOf(header.dropLast(missing) + named) + rows.drop(1).dropLast(1)
}

// A table whose last row is a cell short, the text having set two of its cells on one line ("Gargantuan 64 gallons"):
// the cell split where its two halves are of the kinds of their columns' cells above, a word and a number, or two
// cells each starting with a capital.
private fun lastRowSplit(rows: List<List<String>>): List<List<String>> {
    val last = rows.last()
    val width = last.size
    if (rows.size < 3 || last.last().isNotEmpty() || last.dropLast(1).any { it.isEmpty() }) return rows
    if (rows.drop(1).dropLast(1).any { row -> row.any { it.isEmpty() } }) return rows
    val above = rows.drop(1).dropLast(1)
    fun kind(column: Int) = above.map { NUMERIC.matches(it[column]) }.distinct().singleOrNull()
    for (column in width - 2 downTo 0) {
        val words = wordsOf(last[column])
        if (words.size > SPLIT_MOST_WORDS) continue
        val cut = (1 until words.size).firstOrNull { at ->
            val left = words.take(at).joinToString(" ")
            val right = words.drop(at).joinToString(" ")
            kind(column) == NUMERIC.matches(left) && kind(column + 1) == NUMERIC.matches(right) &&
                (NUMERIC.matches(left) != NUMERIC.matches(right) || (upperStart(right) && at == 1 && words.size - at >= 2))
        } ?: continue
        val split = last.take(column) + words.take(cut).joinToString(" ") + words.drop(cut).joinToString(" ") + last.drop(column + 1).dropLast(1)
        return rows.dropLast(1) + listOf(split)
    }
    return rows
}

// The most words of a last row's cell [lastRowSplit] splits: two short cells, not a sentence.
private const val SPLIT_MOST_WORDS = 6

// A table whose columns each hold one kind of cell, words or numbers, at least one of each, under a header of words:
// "Spell" over names and "Charge Cost" over numbers. Read so before by counts, where a column of numbers would count.
private fun byKinds(cells: List<String>): List<List<String>>? {
    for (width in 2..MOST_KINDS) {
        val header = cells.take(width)
        val data = cells.drop(width)
        if (data.size < 3 * width || data.size % width != 0 || header.any { NUMERIC.matches(it) }) continue
        val kinds = (0 until width).map { column -> data.filterIndexed { at, _ -> at % width == column }.map { NUMERIC.matches(it) }.distinct() }
        if (kinds.all { it.size == 1 } && kinds.map { it.single() }.distinct().size == 2) return listOf(header) + data.chunked(width)
    }
    return null
}

// The widest table [byKinds] reads.
private const val MOST_KINDS = 4

// Column labels the text ran into one cell, each a word cut short: "Dex. Con. Int.".
private val ABBREVIATIONS = Regex("""(?U)\p{Lu}\p{Ll}{1,3}\.(?: \p{Lu}\p{Ll}{1,3}\.)+""")

// The cells with a header of words said again further down, where the table goes on over a page, left out. A header
// said again straight after itself is a table set in halves side by side, and stays.
private fun withoutHeaderAgain(cells: List<String>): List<String> {
    for (width in 4 downTo 2) {
        val header = cells.take(width)
        if (cells.size < 3 * width || header.any { NUMERIC.matches(it) } || cells.subList(width, 2 * width) == header) continue
        val again = (2 * width..cells.size - width).filter { cells.subList(it, it + width) == header }
        if (again.isEmpty()) continue
        return cells.filterIndexed { at, _ -> again.none { at in it until it + width } }
    }
    return cells
}

// A table set in two halves side by side, its header said twice: the left half's rows, then the right's.
private fun sideBySide(cells: List<String>): List<List<String>>? {
    for (half in 1..3) {
        val header = cells.take(half)
        val uneven = (cells.size - 2 * half) % (2 * half)
        if (cells.size <= 4 * half || header != cells.subList(half, 2 * half) || (uneven != 0 && uneven != half)) continue
        // The right half a row short where the halves are uneven.
        val rows = cells.drop(2 * half).chunked(2 * half).map { it + List(2 * half - it.size) { "" } }
        return listOf(header) + rows.map { it.take(half) } + rows.map { it.drop(half) }.filter { row -> row.any { it.isNotEmpty() } }
    }
    return null
}

// A count of a first column: a number, a range starting at it, an ordinal or a number and more.
private val COUNT = Regex("""^(\d+)(?:–\d+|st|nd|rd|th|\+)?$""")

private fun countOf(cell: String): Int? = COUNT.matchEntire(cell)?.groupValues?.get(1)?.toInt()

// The columns most of the SRD's tables keep within, and the most any has: a spell slot table's level and its nine
// slot levels, with some to spare. A table is read as wider than most only where its header and every row are that
// wide to the cell.
private const val MOST_USUAL_COLUMNS = 9
private const val MOST_COLUMNS = 12

private class Counts(val from: Int, val width: Int, val firstWidth: Int, val at: List<Int>) {
    /** The rows the text broke or ran together, a cell more or fewer than [width]. */
    val shifted: Int = at.zipWithNext().count { (a, b) -> b - a != width }
}

// The rows of a table whose first column counts up, cut at each count, its header first; or null.
private fun byCounts(cells: List<String>): List<List<String>>? {
    val counts = countsAmong(cells) ?: return null
    val width = counts.width
    // A header of words over rows whose count stands after a name, as a belt's strength does: rows of [width] cells.
    val shift = counts.from - width
    if (shift in 1 until width && counts.shifted == 0 && (cells.size - width) % width == 0 && cells.take(width).none { NUMERIC.matches(it) }) {
        return cells.chunked(width)
    }
    // A header a cell short over rows of [width], the first row's count a word: the header's two last words run together.
    if (shift == width - 1 && (cells.size - shift) % width == 0 && cells.take(shift).none { NUMERIC.matches(it) }) {
        val split = cells.take(shift).indexOfFirst { wordsOf(it).size >= 2 }
        if (split >= 0) {
            val words = wordsOf(cells[split])
            val header = cells.take(shift).toMutableList().apply {
                set(split, words.dropLast(1).joinToString(" "))
                add(split + 1, words.last())
            }
            return listOf(header) + cells.drop(shift).chunked(width)
        }
    }
    // Whole rows before the first count, "Cantrip" before "1": rows of their own after a header of [width].
    if (counts.from > width && counts.from % width == 0 && counts.shifted == 0 && cells.take(width).none { NUMERIC.matches(it) } &&
        (cells.size - counts.from) % width == 0
    ) {
        return cells.chunked(width)
    }
    val header = cells.take(counts.from).toMutableList()
    val first = cells.subList(counts.from, counts.at[1]).toMutableList()
    // A heading set among the first row's cells goes back to the header, where its column is.
    while (first.size > width) {
        val extra = first.indices.firstOrNull { it > 0 && titleCase(first[it]) && !NUMERIC.matches(first[it]) } ?: first.lastIndex
        header.add(minOf(extra, header.size), first.removeAt(extra))
    }
    val ends = counts.at.drop(1) + minOf(cells.size, counts.at.last() + width)
    val rows = listOf(first) + counts.at.drop(1).zip(ends.drop(1)) { from, to -> fitted(cells.subList(from, to), width) }
    val rest = cells.drop(ends.last()).chunked(width)
    return listOf(headerOf(header, width)) + rows + rest
}

// The counts of a first column [cells] read best as rows: the most rows, then the fewest the text broke or ran
// together, then the narrowest first row; or null where no width gives three rows covering most of the cells.
private fun countsAmong(cells: List<String>): Counts? {
    var best: Counts? = null
    for (from in 1 until minOf(12, cells.size)) {
        val start = countOf(cells[from]) ?: continue
        for (width in 2..MOST_COLUMNS) {
            for (firstWidth in width..width + 2) {
                val counts = Counts(from, width, firstWidth, countsFrom(cells, from, start, width, firstWidth))
                val covered = minOf(cells.size, counts.at.last() + width) - from
                if (counts.at.size < 3 || covered < 0.8 * (cells.size - from)) continue
                if (width > MOST_USUAL_COLUMNS && (from != width || firstWidth != width || counts.shifted > 0)) continue
                if (best == null || better(counts, best)) best = counts
            }
        }
    }
    return best
}

private fun better(counts: Counts, than: Counts): Boolean = when {
    counts.at.size != than.at.size -> counts.at.size > than.at.size
    counts.shifted != than.shifted -> counts.shifted < than.shifted
    else -> counts.firstWidth < than.firstWidth
}

// Where the counts fall from [from]: each the next cell [width] on, or one either side of it where the text broke a
// cell in two or ran two together, every count above the one before.
private fun countsFrom(cells: List<String>, from: Int, start: Int, width: Int, firstWidth: Int): List<Int> {
    val at = mutableListOf(from)
    var next = from + firstWidth
    var last = start
    while (true) {
        val near = listOf(next, next + 1, next - 1).filter { it > at.last() && it < cells.size && (countOf(cells[it]) ?: -1) > last }
        if (near.isEmpty() || (at.size > 1 && near[0] != next && at.size < 3)) break
        next = near[0]
        last = countOf(cells[next]) ?: break
        at += next
        next += width
    }
    return at
}

// A header of [width] cells: a roll and its result written as one cell split, too few padded, too many run together.
private fun headerOf(header: List<String>, width: Int): List<String> {
    val dice = if (header.size == 1 && width == 2) DICE_AND_RESULT.matchEntire(header[0]) else null
    val cells = (dice?.groupValues?.drop(1) ?: header).toMutableList()
    // A header of two labels the text set on one line, "Hit Points Effect": the last word a label of its own.
    val words = wordsOf(cells.singleOrNull().orEmpty())
    if (width == 2 && cells.size == 1 && words.size in 3..4 && titleCase(cells[0]) && upperStart(words.last())) {
        cells[0] = words.dropLast(1).joinToString(" ")
        cells += words.last()
    }
    return if (cells.size <= width) cells + List(width - cells.size) { "" } else cells.take(width - 1) + cells.drop(width - 1).joinToString(" ")
}

private val DICE_AND_RESULT = Regex("""^(\d*d\d+) (.+)$""")

// A row of [width] cells: too many has its last cells run together, too few is padded.
private fun fitted(row: List<String>, width: Int): List<String> =
    if (row.size > width) row.take(width - 1) + row.drop(width - 1).joinToString(" ") else row + List(width - row.size) { "" }

// The number of columns whose cells, under a header of words, best keep numbers under numbers and words under words.
private fun columnsOf(cells: List<String>): Int {
    var best = 1
    var bestScore = -1.0
    for (width in 2 until minOf(9, cells.size / 2 + 1)) {
        val header = cells.take(width)
        val data = cells.drop(width)
        if (data.isEmpty() || header.any { NUMERIC.matches(it) && !DICE.matches(it) }) continue
        var score = (0 until width).sumOf { column ->
            val kinds = data.filterIndexed { at, _ -> at % width == column }.map { NUMERIC.matches(it) }
            maxOf(kinds.count { it }, kinds.count { !it }).toDouble() / kinds.size
        } / width
        if (data.size % width == 0) score += 0.05
        if (width == 2) score += 0.01
        if (score > bestScore) {
            best = width
            bestScore = score
        }
    }
    return best
}

private val DICE = Regex("""\d*d\d+""")
