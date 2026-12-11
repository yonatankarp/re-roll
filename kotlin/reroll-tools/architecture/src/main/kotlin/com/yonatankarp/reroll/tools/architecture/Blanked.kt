package com.yonatankarp.reroll.tools.architecture

/**
 * A build file's text with its comments and what its texts in quotes hold blanked ([bare]), each blanked character a
 * space so it lines up with the text. A text's `${…}` is blanked with it.
 *
 * shortcut: a text holding a quote inside its `${…}`, and a quote in a character literal, end the text early; a build
 * file that writes either near a dependency would need a real Kotlin reader.
 */
internal class Blanked(private val text: String) {
    private val blanked = StringBuilder(text)
    private var at = 0

    val bare: String

    init {
        while (at < text.length) {
            when {
                text.startsWith("//", at) -> blank(text.indexOf('\n', at).takeIf { it >= 0 } ?: text.length)
                text.startsWith("/*", at) -> blank(text.indexOf("*/", at + 2).takeIf { it >= 0 }?.plus(2) ?: text.length)
                text.startsWith(RAW, at) -> quoted(RAW)
                text[at] == '"' -> quoted("\"")
                else -> at++
            }
        }
        bare = blanked.toString()
    }

    /** A text in [quote]s: its quotes kept, what it holds blanked. */
    private fun quoted(quote: String) {
        at += quote.length
        var end = at
        while (end < text.length && !text.startsWith(quote, end) && (quote == RAW || text[end] != '\n')) {
            end += if (quote != RAW && text[end] == '\\') 2 else 1
        }
        blank(minOf(end, text.length))
        at = minOf(end + quote.length, text.length)
    }

    /** Blanks from [at] up to [end]; line breaks stay. */
    private fun blank(end: Int) {
        for (index in at until end) {
            if (text[index] != '\n') blanked[index] = ' '
        }
        at = end
    }

    private companion object {
        const val RAW = "\"\"\""
    }
}
