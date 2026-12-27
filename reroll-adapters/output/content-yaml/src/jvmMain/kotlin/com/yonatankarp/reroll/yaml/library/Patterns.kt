package com.yonatankarp.reroll.yaml.library

import java.util.regex.Pattern

/**
 * The characters a pattern's `\s` stands for in the coverage files' patterns, which a book's text is matched with:
 * the no-break and other wide spaces its pages print included, not only ASCII's.
 */
private const val SPACES = """\t\n\u000B\f\r    -     　﻿"""

/**
 * The pattern [source] as the coverage files write it, `\s` any space a book prints, matching letters in either case
 * when [ignoreCase], Unicode's included.
 */
internal fun pattern(source: String, ignoreCase: Boolean = true): Regex {
    val written = StringBuilder()
    var inClass = false
    var at = 0
    while (at < source.length) {
        val c = source[at]
        if (c == '\\' && at + 1 < source.length) {
            val next = source[at + 1]
            written.append(
                when {
                    next == 's' && inClass -> SPACES
                    next == 's' -> "[$SPACES]"
                    next == 'S' && !inClass -> "[^$SPACES]"
                    else -> "$c$next"
                },
            )
            at += 2
            continue
        }
        if (c == '[' && !inClass) inClass = true else if (c == ']' && inClass) inClass = false
        written.append(c)
        at++
    }
    val flags = if (ignoreCase) Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE else 0
    return Pattern.compile(written.toString(), flags).toRegex()
}
