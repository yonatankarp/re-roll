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
