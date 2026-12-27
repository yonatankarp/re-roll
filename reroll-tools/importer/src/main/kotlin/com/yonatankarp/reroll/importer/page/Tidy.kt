package com.yonatankarp.reroll.importer.page

private val spaces = JsRegex("[ \\t\u00A0]+", "g")
private val emptyEmphasis = JsRegex("""\*\*\s*\*\*|\*\s+\*(?=\S)""", "g")
private val lineBreak = JsRegex("""\s*\n\s*""", "g")
private val outerSpaces = JsRegex("""^\s+|\s+$""", "g")

/**
 * A run of a page's text made one line: its entities read, its spaces and tabs run together, an emphasis left empty
 * (bold round nothing, or italics closed and opened again across a space) made a space, its line breaks and the space
 * round them made one space, and the spaces at either end taken off.
 */
internal fun tidy(text: String): String =
    trimmed(lineBreak.replace(emptyEmphasis.replace(spaces.replace(decodeEntities(text), " "), " "), " "))

/** [text] with the spaces and line breaks at either end taken off, the Unicode spaces among them. */
internal fun trimmed(text: String): String = outerSpaces.replace(text, "")
