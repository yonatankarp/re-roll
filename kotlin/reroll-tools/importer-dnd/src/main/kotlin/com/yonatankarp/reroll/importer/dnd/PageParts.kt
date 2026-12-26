package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex

private val partTag = JsRegex("""<(\/?)(div|section|article|main|aside|body)\b[^>]*>""", "gi")

/**
 * The parts of a saved page that hold others (its body, its sections and articles, its divisions and asides), each
 * from where it opens to where it closes, or to the page's end where it never does. A close that matches no part open
 * is passed over.
 */
internal class PageParts(html: String) {
    private val length = html.length

    private class Part(val name: String, val start: Int, var end: Int)

    private val parts: List<Part> = run {
        val all = mutableListOf<Part>()
        val open = mutableListOf<Part>()
        for (tag in partTag.findAll(html)) {
            val name = tag.groupValues[2].lowercase()
            if (tag.groupValues[1].isEmpty()) {
                Part(name, tag.range.first, html.length).also {
                    all += it
                    open += it
                }
            } else {
                val at = open.indexOfLast { it.name == name }
                if (at < 0) continue
                open[at].end = tag.range.first
                while (open.size > at) open.removeAt(open.lastIndex)
            }
        }
        all
    }

    /**
     * Where the innermost part opened before [from] and still open at [to] closes, or the page's end where there is
     * none: a chapter a book prints as a part of its own ends there, and nothing of the next one belongs to it.
     */
    fun endAround(from: Int, to: Int): Int =
        parts.lastOrNull { it.start < from && it.end >= to }?.end ?: length
}
