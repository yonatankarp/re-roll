package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The ranges of [lines] that hold a table: four or more runs of a few short lines between blank lines, none an entry
 * the chapter's [entry] names, with prose at either edge left out, and not headings each followed by a paragraph.
 */
internal fun tableRunsIn(lines: List<String>, entry: Regex?): List<IntRange> {
    val byLines = lineTablesIn(lines)
    return (byLines + cellTablesIn(lines, entry).filter { cells -> byLines.none { it.first <= cells.last && cells.first <= it.last } })
        .sortedBy { it.first }
}

// The tables of [lines] read cell by cell, as [tableRunsIn] says.
private fun cellTablesIn(lines: List<String>, entry: Regex?): List<IntRange> {
    val runs = runsOf(lines)
    val found = mutableListOf<IntRange>()
    var at = 0
    while (at < runs.size) {
        var end = at
        while (end < runs.size && cellLike(lines, runs[end]) && !startsAnEntry(lines, runs, end, entry)) end++
        var first = at
        var last = end
        while (last - first >= MIN_CELLS && (wordCount(lines, runs[first]) >= LONG ||
                (runs[first].count() == 1 && wordCount(lines, runs[first + 1]) >= LONG))
        ) {
            first++
        }
        while (last - first >= MIN_CELLS && !CHOICE.containsMatchIn(lines[runs[last - 1].first]) &&
            ((wordCount(lines, runs[last - 1]) >= LONG && proseAtTheEnd(lines, runs[last - 1])) || headedParagraph(lines.slice(runs[last - 1])) ||
                FEATURE_HEADING.matches(lines[runs[last - 1].first]))
        ) {
            last--
        }
        // A heading after a table, on a line of its own over the paragraph it heads.
        if (last - first > MIN_CELLS && headingOver(lines, runs[last - 1], runs.getOrNull(last)) &&
            fullLastRow(lines, runs.subList(first, last - 1)) && !fullLastRow(lines, runs.subList(first, last))
        ) {
            last--
        }
        if (last - first >= MIN_CELLS && !prosePairs(lines, runs.subList(first, last))) {
            found += headerLineBefore(lines, runs.getOrNull(first - 1), runs[first].first)..runs[last - 1].last
            at = end
        } else {
            at++
        }
    }
    return found
}

// Where a table starting at line [start] starts, its first header cell taken in where the text set it as the last line
// of the [before] run with no blank line between: a short title-case line after a sentence ended.
private fun headerLineBefore(lines: List<String>, before: IntRange?, start: Int): Int {
    if (before == null || before.count() < 2) return start
    val line = lines[before.last]
    val cell = (wordsOf(line).size <= 3 && titleCase(line) && !ended(line) && ended(lines[before.last - 1])) || SLOT_LEVELS.matches(line)
    return if (cell) before.last else start
}

// What a class's starting equipment, the last cell of its core traits, starts with: long, but a cell.
private val CHOICE = Regex("""^Choose A(?:, B,)? or [BC]:""")

// The fewest runs a table has.
private const val MIN_CELLS = 4

// The words of a run that is prose rather than a cell, at a table's edge.
private const val LONG = 15

// A run short enough to be a table's cell: a few lines, no stat block's line and no list's item.
private fun cellLike(lines: List<String>, run: IntRange): Boolean {
    val text = lines.slice(run)
    if (text.any { ABILITY_ROW.matches(it) || STAT_LABELS.any { label -> label != "Speed" && it.startsWith("$label ") } }) return false
    return text.size <= 4 && text.sumOf { it.length } <= 200 && text.none { it.startsWith("•") }
}

// Whether the run [at] is an entry's name, or the line that tells its kind.
private fun startsAnEntry(lines: List<String>, runs: List<IntRange>, at: Int, entry: Regex?): Boolean {
    if (entry == null) return false
    val after = runs.getOrNull(at + 1)?.let { lines[it.first] }.orEmpty()
    return entry.containsMatchIn(lines[runs[at].first]) || (runs[at].count() == 1 && entry.containsMatchIn(after))
}

private fun wordCount(lines: List<String>, run: IntRange): Int = lines.slice(run).sumOf { wordsOf(it).size }

// A paragraph's lines set across a page's width, as prose is and a cell is not.
private fun wide(text: List<String>): Boolean = text.size >= 3 && text.dropLast(1).all { it.length >= 40 }

// A run at a table's end that is prose: going on from a sentence, set wide, or going on to the next.
private fun proseAtTheEnd(lines: List<String>, run: IntRange): Boolean =
    lowerStart(lines[run.first]) || wide(lines.slice(run)) || !ended(lines[run.last])

// A heading and the sentence under it, run together with no blank line between, after a table: "Combat Encounters"
// over "The following features can make…".
private fun headedParagraph(text: List<String>): Boolean =
    text.size >= 2 && titleCase(text[0]) && !ended(text[0]) && upperStart(text[1]) && wordsOf(text.drop(1).joinToString(" ")).size >= SENTENCE

// Whether [run] is a heading alone over the paragraph [next].
private fun headingOver(lines: List<String>, run: IntRange, next: IntRange?): Boolean =
    next != null && run.count() == 1 && titleCase(lines[run.first]) && !NUMERIC.matches(lines[run.first]) && !ended(lines[run.first]) &&
        upperStart(lines[next.first]) && wordCount(lines, next) >= LONG && !RUN_IN_START.containsMatchIn(lines[next.first])

// Whether the table of [runs] ends in a whole row, no cell of its last left empty.
private fun fullLastRow(lines: List<String>, runs: List<IntRange>): Boolean =
    rowsOfCells(runs.map { lines.slice(it).joinToString(" ") }).last().none { it.isEmpty() }

// A paragraph that starts with a run-in heading, "Hit Points. An object…", as a section's paragraph goes on after a table.
private val RUN_IN_START = Regex("""^[A-Z][\w’'-]*(?: [\w’'-]+){0,4}\. [A-Z]""")

// The fewest words of the sentence under such a heading.
private const val SENTENCE = 8

// Whether the runs read as headings each followed by a paragraph, prose rather than a table.
private fun prosePairs(lines: List<String>, runs: List<IntRange>): Boolean {
    val texts = runs.map { lines.slice(it) }
    if (texts.any { NUMERIC.matches(it.joinToString(" ")) }) return false
    if (texts.count(::wide) * 3 >= texts.size) return true
    val pairs = texts.zipWithNext().count { (head, paragraph) ->
        val text = paragraph.joinToString(" ")
        head.size == 1 && titleCase(head[0]) && !ended(head[0]) && upperStart(text) && wordsOf(text).size >= 6
    }
    return pairs * 2 >= (texts.size - 1) * 0.6
}
