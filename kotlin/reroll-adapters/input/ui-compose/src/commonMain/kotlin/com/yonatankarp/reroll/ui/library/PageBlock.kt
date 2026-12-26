package com.yonatankarp.reroll.ui.library

import com.yonatankarp.reroll.application.port.input.library.withoutReadAloudMarks

/** A piece of a book's page as the library sets it: a heading, a paragraph, an item of a list, or a table. */
internal sealed interface PageBlock {
    /** A heading inside the section, its words as printed. */
    data class Heading(val text: String) : PageBlock

    /** A paragraph, run by run. */
    data class Paragraph(val runs: List<Run>) : PageBlock

    /** An item of a list, run by run. */
    data class Item(val runs: List<Run>) : PageBlock

    /** A table: its [header]'s cells, then its [rows]', each row as many cells as the header. */
    data class Table(val header: List<Cell>, val rows: List<List<Cell>>) : PageBlock

    /** A table's cell, run by run. */
    data class Cell(val runs: List<Run>)

    /** Words set alike: in [bold], in [italic], both or neither. */
    data class Run(val text: String, val bold: Boolean = false, val italic: Boolean = false)
}

/**
 * The page a section's [markdown] sets: its paragraphs, list items, tables and headings in order, each paragraph's words with
 * the emphasis its marks give them, the marks themselves and the library's read-aloud marks not printed; a heading opening the section that says its own
 * [heading] is left out, since the page heads it already.
 */
internal fun pageOf(markdown: String, heading: String): List<PageBlock> {
    val blocks = withoutReadAloudMarks(markdown).replace(HEADING_LINE) { "\n${it.value}\n" }.split(BLANK).map { it.trim() }.filter { it.isNotEmpty() }
    val page = blocks.flatMap { block ->
        val lines = block.lines()
        when {
            block.startsWith("#") -> listOf(PageBlock.Heading(plain(block.trimStart('#').trim())))
            lines.size >= 2 && lines.all { it.startsWith("|") } && RULE.matches(lines[1]) -> listOf(tableOf(lines))
            lines.all { ITEM.containsMatchIn(it) } -> lines.map { PageBlock.Item(runsOf(it.replace(ITEM, ""))) }
            else -> listOf(PageBlock.Paragraph(runsOf(lines.joinToString(" ") { it.trim() })))
        }
    }
    val first = page.firstOrNull()
    return if (first is PageBlock.Heading && first.text == plain(heading)) page.drop(1) else page
}

// A table's lines, its header's then the rule under it then its rows', each row cut or padded to the header's cells.
private fun tableOf(lines: List<String>): PageBlock.Table {
    val header = cellsOf(lines[0])
    val rows = lines.drop(2).map { line -> cellsOf(line).take(header.size).let { it + List(header.size - it.size) { PageBlock.Cell(emptyList()) } } }
    return PageBlock.Table(header, rows)
}

// A table's line as its cells, split at each bar but one a backslash marks as the cell's own.
private fun cellsOf(line: String): List<PageBlock.Cell> =
    line.trim().removePrefix("|").removeSuffix("|").split(CELL_BAR).map { PageBlock.Cell(runsOf(it.trim().replace("\\|", "|"))) }

// The words of [text] in runs, each pair of marks hugging words making them bold (two), italic (one) or both (three).
private fun runsOf(text: String): List<PageBlock.Run> {
    val runs = mutableListOf<PageBlock.Run>()
    var at = 0
    for (match in EMPHASIS.findAll(text)) {
        if (match.range.first > at) runs += PageBlock.Run(text.substring(at, match.range.first))
        val marks = match.groupValues[1].length
        runs += PageBlock.Run(match.groupValues[2], bold = marks >= 2, italic = marks != 2)
        at = match.range.last + 1
    }
    if (at < text.length) runs += PageBlock.Run(text.substring(at))
    return runs
}

private fun plain(text: String): String = text.replace(EMPHASIS, "$2")

private val BLANK = Regex("""\n\s*\n""")
private val HEADING_LINE = Regex("(?m)^#{1,6} .*$")
private val RULE = Regex("""^\|(\s*:?-+:?\s*\|)+$""")
private val CELL_BAR = Regex("""(?<!\\)\|""")
private val ITEM = Regex("""^\s*[-*] """)
private val EMPHASIS = Regex("""(\*{1,3})(?=\S)(.+?)(?<=\S)\1""")
