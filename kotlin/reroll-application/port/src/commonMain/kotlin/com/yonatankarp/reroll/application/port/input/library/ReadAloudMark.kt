package com.yonatankarp.reroll.application.port.input.library

/**
 * The line a book's library opens each read-aloud blockquote with: the boxed text a DM reads to the players, as against
 * a sidebar's or another box's blockquote, which has none. It is no word of the book, so a view that prints the book's
 * words leaves it out ([withoutReadAloudMarks]).
 */
const val READ_ALOUD_MARK = "> [!read-aloud]"

/** [markdown] without its read-aloud marks' lines: what the book prints. */
fun withoutReadAloudMarks(markdown: String): String =
    if (READ_ALOUD_MARK !in markdown) markdown else markdown.split("\n").filterNot { it == READ_ALOUD_MARK }.joinToString("\n")

/**
 * Each read-aloud box of [markdown], in the order written: a blockquote whose first line is [READ_ALOUD_MARK], as its
 * lines with their ends trimmed, the mark's first. The one count of boxes, so a link's box number and the boxes a
 * reader reads aloud agree.
 */
fun readAloudBoxes(markdown: String): List<List<String>> {
    val quotes = mutableListOf<MutableList<String>>()
    var quoting = false
    for (line in markdown.split("\n").map(String::trimEnd)) {
        val quoted = line.startsWith(">")
        if (quoted && !quoting) quotes += mutableListOf<String>()
        if (quoted) quotes.last() += line
        quoting = quoted
    }
    return quotes.filter { it.first() == READ_ALOUD_MARK }
}
