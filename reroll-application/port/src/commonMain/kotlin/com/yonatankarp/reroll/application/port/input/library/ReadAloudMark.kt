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

/**
 * [markdown] without its read-aloud boxes, those [readAloudBoxes] gives: the notes for the DM printed around them, the
 * rest as written; or null where only headings are left.
 */
fun notesBesideBoxes(markdown: String): String? {
    var quoting = false
    var boxed = false
    val notes = markdown.split("\n").filterNot { line ->
        val quoted = line.startsWith(">")
        if (quoted && !quoting) boxed = line.trimEnd() == READ_ALOUD_MARK
        quoting = quoted
        quoted && boxed
    }
    return notes.joinToString("\n").trimEnd().takeIf { notes.any { line -> !HEADING_LINE.containsMatchIn(line) && line.any(Char::isLetterOrDigit) } }
}

private val HEADING_LINE = Regex("^#{1,6}\\s")

/**
 * [boxes] as read aloud, or none where every one is already in [shown], the scene's own text, word for word once runs of
 * spaces and curly or straight quote marks are set alike: a drawer that only repeats what the page shows adds nothing.
 */
fun readAloudBeyond(boxes: List<String>, shown: String?): List<String> {
    val page = shown?.let(::plain) ?: return boxes
    return if (boxes.all { holds(page, plain(it)) }) emptyList() else boxes
}

// Whether [part] stands in [page] as whole words: a letter beside it would make it part of another word.
private fun holds(page: String, part: String): Boolean = Regex("(?<!\\p{L})${Regex.escape(part)}(?!\\p{L})").containsMatchIn(page)

private val QUOTES = mapOf('‘' to '\'', '’' to '\'', '“' to '"', '”' to '"')

// The words of [text] one space apart, its quote marks straight.
private fun plain(text: String): String = text.map { QUOTES[it] ?: it }.joinToString("").split(Regex("\\s+")).filter(String::isNotEmpty).joinToString(" ")
