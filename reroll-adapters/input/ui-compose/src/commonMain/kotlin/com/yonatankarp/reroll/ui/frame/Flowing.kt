package com.yonatankarp.reroll.ui.frame

/**
 * A licence's [text], hard-wrapped at its file's width, as paragraphs that flow to the width they are shown at: the
 * lines of a paragraph joined by a space, their indents dropped. A blank line still parts paragraphs, and a line keeps
 * its own line where it starts a list item (`*`, `-`, `o`, `1.`, `(a)`, `ii)`), follows a short line (a heading, a
 * copyright holder's line, an address), is a rule with no words, or is a source file's comment quoted line by line
 * after `#`. Runs of spaces close up to one. Only whitespace changes; every word stays as written.
 */
fun flowing(text: String): String {
    val lines = text.lines()
    val width = lines.maxOf { it.trimEnd().length }
    val written = mutableListOf<String>()
    var runsOn = false
    for (line in lines) {
        val words = line.trim().replace(SPACES, " ")
        when {
            words.isEmpty() -> if (written.lastOrNull()?.isNotEmpty() == true) written += ""
            runsOn && !standsAlone(words) -> written[written.lastIndex] += " $words"
            else -> written += words
        }
        // A hard-wrapped line reaches past two thirds of the file's width; a shorter one ended its line on purpose.
        runsOn = !words.startsWith(COMMENT) && words.any(Char::isLetterOrDigit) &&
            line.trimEnd().length * RUN_ON_DENOMINATOR >= width * RUN_ON_NUMERATOR
    }
    return written.joinToString("\n").trim()
}

/** Whether a trimmed [line] keeps a line of its own: a quoted comment's, a list item's first, or a rule with no words. */
private fun standsAlone(line: String): Boolean =
    line.startsWith(COMMENT) || LIST_ITEM.containsMatchIn(line) || line.none(Char::isLetterOrDigit)

/** What starts each line of a source file's comment a licence quotes. */
private const val COMMENT = '#'

/** A run of spaces or tabs inside a line. */
private val SPACES = Regex("\\s+")

/** A list item's mark at a line's start: a bullet, or a number, letter or roman numeral ending in `.` or `)`. */
private val LIST_ITEM = Regex("""^(?:[*\-+•o]|\(?(?:\d+|[a-zA-Z]|[ivxIVX]+)[.)])\s""")

private const val RUN_ON_NUMERATOR = 2
private const val RUN_ON_DENOMINATOR = 3
