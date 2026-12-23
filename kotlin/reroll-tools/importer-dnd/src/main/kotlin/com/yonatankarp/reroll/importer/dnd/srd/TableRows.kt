package com.yonatankarp.reroll.importer.dnd.srd

/** A cell that holds a number, a roll, a price, a weight or a dash, rather than words. */
internal val NUMERIC = Regex("""(?U)^([+−-]?[\d,./–]+\b.*|—|\d+d\d+.*|[\d,]+ (GP|SP|CP|lb\.).*|\d.*)$""")

/**
 * The rows of a table from its [cells], read row by row, its header first: halves set side by side, the left's rows
 * then the right's; rows cut at a first column that counts up (levels, rolls); or else as many columns as best fit
 * the kinds of their cells, numbers under numbers and words under words.
 */
internal fun rowsOfCells(cells: List<String>): List<List<String>> {
    val rows = sideBySide(cells) ?: byCounts(cells) ?: cells.chunked(columnsOf(cells))
    val width = rows.first().size
    return rows.map { it + List(width - it.size) { "" } }
}

// A table set in two halves side by side, its header said twice: the left half's rows, then the right's.
private fun sideBySide(cells: List<String>): List<List<String>>? {
    for (half in 1..3) {
        val header = cells.take(half)
        if (cells.size <= 4 * half || header != cells.subList(half, 2 * half) || (cells.size - 2 * half) % (2 * half) != 0) continue
        val rows = cells.drop(2 * half).chunked(2 * half)
        return listOf(header) + rows.map { it.take(half) } + rows.map { it.drop(half) }.filter { row -> row.any { it.isNotEmpty() } }
    }
    return null
}

// A count of a first column: a number, a range starting at it, an ordinal or a number and more.
private val COUNT = Regex("""^(\d+)(?:–\d+|st|nd|rd|th|\+)?$""")

private fun countOf(cell: String): Int? = COUNT.matchEntire(cell)?.groupValues?.get(1)?.toInt()

private class Counts(val from: Int, val width: Int, val firstWidth: Int, val at: List<Int>)

// The rows of a table whose first column counts up, cut at each count, its header first; or null.
private fun byCounts(cells: List<String>): List<List<String>>? {
    var best: Counts? = null
    for (from in 1 until minOf(12, cells.size)) {
        val start = countOf(cells[from]) ?: continue
        for (width in 2..9) {
            for (firstWidth in width..width + 2) {
                val at = countsFrom(cells, from, start, width, firstWidth)
                val covered = minOf(cells.size, at.last() + width) - from
                if (at.size < 3 || covered < 0.8 * (cells.size - from)) continue
                val kept = best
                if (kept == null || at.size > kept.at.size || (at.size == kept.at.size && firstWidth < kept.firstWidth)) {
                    best = Counts(from, width, firstWidth, at)
                }
            }
        }
    }
    val counts = best ?: return null
    val width = counts.width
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
    val cells = dice?.groupValues?.drop(1) ?: header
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
