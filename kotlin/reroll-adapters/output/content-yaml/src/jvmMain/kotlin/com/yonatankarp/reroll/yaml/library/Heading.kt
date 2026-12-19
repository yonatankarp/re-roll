package com.yonatankarp.reroll.yaml.library

/**
 * A heading of a [book]'s library, in its [file], at its [level], with its [text]: [id] is `<book>/<file stem>` for a
 * file's first heading, else `…#<slug>`, numbered from 2 where the file repeats one.
 */
data class Heading(val id: String, val book: String, val file: String, val level: Int, val text: String)

private val HEADING = pattern("""^(#{1,6})\s+(.+?)\s*#*\s*$""", ignoreCase = false)
private val EMPHASIS = Regex("[*_`]")

/** The headings of the Markdown [markdown] of a [book]'s library [file], in the order written. */
fun headingsOf(book: String, file: String, markdown: String): List<Heading> {
    val stem = file.removeSuffix(".md")
    val seen = mutableSetOf<String>()
    val found = mutableListOf<Heading>()
    for (line in markdown.split("\n")) {
        val match = HEADING.find(line) ?: continue
        val text = match.groupValues[2].replace(EMPHASIS, "").trim()
        if (text.isEmpty()) continue
        var id = "$book/$stem"
        if (found.isNotEmpty()) {
            val base = "$id#${slug(text).ifEmpty { "heading" }}"
            id = base
            var n = 2
            while (id in seen) id = "$base-${n++}"
        }
        seen += id
        found += Heading(id, book, file, match.groupValues[1].length, text)
    }
    return found
}
