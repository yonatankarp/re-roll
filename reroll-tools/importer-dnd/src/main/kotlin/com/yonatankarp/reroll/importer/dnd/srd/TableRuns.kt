package com.yonatankarp.reroll.importer.dnd.srd

/**
 * The ranges of [lines] that hold a table: four or more runs of a few short lines between blank lines, none an entry
 * the chapter's [entry] names, with prose at either edge left out, and not headings each followed by a paragraph.
 */
internal fun tableRunsIn(lines: List<String>, entry: Regex?): List<IntRange> {
    val byLines = lineTablesIn(lines)
    // A cell table that starts in a line table and runs past it is the table after it, from the next run of cells.
    val byCells = cellTablesIn(lines, entry).mapNotNull { cells ->
        val over = byLines.filter { it.first <= cells.last && cells.first <= it.last }
        val from = over.maxOfOrNull { it.last + 1 } ?: return@mapNotNull cells
        val start = (from..cells.last).firstOrNull { lines[it].isNotEmpty() } ?: return@mapNotNull null
        cellTablesIn(lines.subList(0, cells.last + 1).mapIndexed { n, line -> if (n < start) "" else line }, entry)
            .firstOrNull { it.first >= start && byLines.none { line -> line.first <= it.last && it.first <= line.last } }
    }
    return (byLines + byCells).sortedBy { it.first }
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
        // Prose before the table: a paragraph, a heading over one, or an entry's name over its kind ("Ring, Rare").
        while (last - first >= MIN_CELLS && (
                wordCount(lines, runs[first]) >= LONG ||
                    (runs[first].count() == 1 && wordCount(lines, runs[first + 1]) >= LONG) ||
                    (entry != null && lines.slice(runs[first]).drop(1).any { entry.containsMatchIn(it) })
                )
        ) {
            first++
        }
        // Prose after the table: a paragraph, a heading run on into its sentence, a class's feature heading, a sentence
        // after cells of a few words, or a heading on a line of its own over prose; the first such heading only where
        // the rows are whole without it and not with it, and above it no paragraph a cell could be.
        var headed = false
        fun sentence(at: Int) = at > first && wordCount(lines, runs[at]) >= LONG && wordsOf(lines[runs[at].first]).size > SHORT_CELL &&
            ended(lines[runs[at].last]) && shortCells(lines, runs.subList(first, at))

        // A heading run on into the sentence that opens what follows the table: "Rules Definitions" over "Here are…".
        fun introduced(at: Int) = at > first && runs[at].count() >= 2 && titleCase(lines[runs[at].first]) && !ended(lines[runs[at].first]) &&
            ended(lines[runs[at].last]) && upperStart(lines[runs[at].first + 1]) &&
            wordsOf(lines.slice(runs[at]).drop(1).joinToString(" ")).size > SHORT_CELL
        while (last - first >= MIN_CELLS) {
            val run = runs[last - 1]
            val prose = (!headed && wordCount(lines, run) >= LONG && proseAtTheEnd(lines, run)) || headedParagraph(lines.slice(run)) ||
                FEATURE_HEADING.matches(lines[run.first]) || sentence(last - 1) || (headed && introduced(last - 1))
            val heading = last - first > MIN_CELLS && headingOver(lines, run, runs.getOrNull(last)) &&
                (last < end || sentence(last - 2) || introduced(last - 2) || lines[run.first] in PART_HEADINGS || (fullLastRow(lines, runs.subList(first, last - 1)) && !fullLastRow(lines, runs.subList(first, last))))
            if (!prose && !heading) break
            headed = headed || heading
            last--
            // A part's heading takes the paragraph set wide before it off the table too.
            if (heading && lines[run.first] in PART_HEADINGS && last - first > MIN_CELLS &&
                wordCount(lines, runs[last - 1]) >= LONG && wide(lines.slice(runs[last - 1]))
            ) {
                last--
            }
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
// of the [before] run with no blank line between: a short title-case line after a sentence ended, or one that ends
// with "…" for its rows to finish ("Your Knowledge of the Target Is …"); or a word the page set in the middle of a
// sentence over a class's spell slot table ("Cantrips").
private fun headerLineBefore(lines: List<String>, before: IntRange?, start: Int): Int {
    if (before == null || before.count() < 2) return start
    val line = lines[before.last]
    val afterSentence = titleCase(line.removeSuffix(" …")) && !ended(line) && ended(lines[before.last - 1]) && (wordsOf(line).size <= 3 || line.endsWith(" …"))
    val slotTable = lines.subList(start, minOf(lines.size, start + SLOT_LABEL_WITHIN)).any { SLOT_LEVELS.matches(it) }
    val cut = slotTable && wordsOf(line).size == 1 && titleCase(line) && !ended(lines[before.last - 1])
    return if (afterSentence || cut || SLOT_LEVELS.matches(line)) before.last else start
}

// The most lines between a slot table's first header cell and its label.
private const val SLOT_LABEL_WITHIN = 8

// Whether most of the [runs] are cells of a few words, as a table of numbers and names has.
private fun shortCells(lines: List<String>, runs: List<IntRange>): Boolean =
    runs.count { wordCount(lines, it) <= SHORT_CELL } >= runs.size * MOSTLY

private const val SHORT_CELL = 4
private const val MOSTLY = 0.8

// The fewest runs a table has.
private const val MIN_CELLS = 4

// The words of a run that is prose rather than a cell, at a table's edge.
private const val LONG = 15

// A run short enough to be a table's cell: a few lines, no stat block's line and no list's item.
private fun cellLike(lines: List<String>, run: IntRange): Boolean {
    val text = lines.slice(run)
    if (text.any { ABILITY_ROW.matches(it) || STAT_LABELS.any { label -> label != "Speed" && statLine(it, label) } }) return false
    return text.size <= 4 && text.sumOf { it.length } <= 200 && text.none { it.startsWith("•") || it.startsWith("Prerequisite:") || it.startsWith("Cost: ") }
}

// Whether [line] is a stat block's line of [label]: a number after the short labels, "HP 52 (8d8 + 16)", not "HP Regained".
private fun statLine(line: String, label: String): Boolean =
    line.startsWith("$label ") && (label.length > 2 || line[label.length + 1].isDigit())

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
    rowsOfCells(runs.map { lines.slice(it).joinToString(" ") }, mended = false).last().none { it.isEmpty() }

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
