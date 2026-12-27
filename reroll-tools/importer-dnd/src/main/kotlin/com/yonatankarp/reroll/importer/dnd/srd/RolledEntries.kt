package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The rows of a table of rolls from its [cells], read in any order (as the text reads a table printed in halves): its
 * header, a die and what it gives, then each roll's range and result, by the range. A range shares its cell with its
 * result, or stands alone and takes the next result the text sets on its own. Null where its cells do not all read so.
 */
internal fun rolledEntries(cells: List<String>): List<List<String>>? {
    val first = cells.indexOfFirst { RANGE.matches(it) || RANGE_AND_RESULT.matches(it) }
    if (first < 1) return null
    val header = cells.take(first)
    val die = header.firstOrNull { DIE.matches(it) } ?: return null
    val gives = header.firstOrNull { !DIE.matches(it) } ?: return null
    if (header.any { it != die && it != gives }) return null
    val rows = mutableListOf<Pair<String, String>>()
    val waiting = ArrayDeque<String>()
    for (cell in cells.drop(first)) {
        val both = RANGE_AND_RESULT.matchEntire(cell)
        when {
            RANGE.matches(cell) -> waiting.addLast(cell)
            both != null -> rows += both.groupValues[1] to both.groupValues[2]
            waiting.isNotEmpty() -> rows += waiting.removeFirst() to cell
            else -> return null
        }
    }
    if (waiting.isNotEmpty() || rows.size < 4 || rows.map { it.first }.toSet().size != rows.size) return null
    return listOf(listOf(die, gives)) + rows.sortedBy { lowest(it.first) }.map { listOf(it.first, it.second) }
}

// The lowest roll of a range, `00` being a hundred.
private fun lowest(range: String): Int = range.substringBefore('–').toInt().let { if (it == 0) 100 else it }

private const val ROLL = """(?:\d{1,2}–\d{2}|\d{2})"""
private val RANGE = Regex(ROLL)
private val RANGE_AND_RESULT = Regex("""($ROLL) (\D.*)""")
private val DIE = Regex("""\d*d\d+""")
