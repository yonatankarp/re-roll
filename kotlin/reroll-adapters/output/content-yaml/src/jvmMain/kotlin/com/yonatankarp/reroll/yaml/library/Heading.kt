package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.application.port.input.library.READ_ALOUD_MARK

/**
 * A heading of a [book]'s library, in its [file], at its [level], with its [text] and what the book prints under it up
 * to the next heading ([body], without the library's read-aloud marks): [id] is `<book>/<file stem>` for a file's first heading, else `…#<slug>`, numbered from
 * 2 where the file repeats one.
 */
data class Heading(val id: String, val book: String, val file: String, val level: Int, val text: String, val body: String)

private val HEADING = pattern("""^(#{1,6})\s+(.+?)\s*#*\s*$""", ignoreCase = false)
private val EMPHASIS = Regex("[*_`]")

// The spaces and line ends at either end of a body, as the text check reads them: Unicode's spaces, the line ends and the
// byte order mark, never the other controls.
private val OUTER_SPACE = Regex("\\A[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+|[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+\\z")

/** The headings of the Markdown [markdown] of a [book]'s library [file], in the order written. */
fun headingsOf(book: String, file: String, markdown: String): List<Heading> {
    val stem = file.removeSuffix(".md")
    val seen = mutableSetOf<String>()
    val found = mutableListOf<Heading>()
    val bodies = mutableListOf<MutableList<String>>()
    for (line in markdown.split("\n")) {
        val match = HEADING.find(line)
        val text = match?.groupValues?.get(2)?.replace(EMPHASIS, "")?.trim().orEmpty()
        if (match == null || text.isEmpty()) {
            if (line != READ_ALOUD_MARK) bodies.lastOrNull()?.add(line)
            continue
        }
        bodies += mutableListOf<String>()
        var id = "$book/$stem"
        if (found.isNotEmpty()) {
            val base = "$id#${slug(text).ifEmpty { "heading" }}"
            id = base
            var n = 2
            while (id in seen) id = "$base-${n++}"
        }
        seen += id
        found += Heading(id, book, file, match.groupValues[1].length, text, "")
    }
    return found.mapIndexed { at, heading -> heading.copy(body = OUTER_SPACE.replace(bodies[at].joinToString("\n"), "")) }
}
