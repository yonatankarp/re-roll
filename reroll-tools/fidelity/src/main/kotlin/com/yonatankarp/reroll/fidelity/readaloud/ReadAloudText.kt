package com.yonatankarp.reroll.fidelity.readaloud

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.page.isReadAloudBox

private val NEXT_HEADING = JsRegex("""<h[1-6][\s>]""")
private val OPEN_TAG = JsRegex("""<([a-z][a-z0-9]*)\b([^>]*)>""", "g")
private val PARAGRAPH = JsRegex("""<p[\s>][\s\S]*?<\/p>""", "g")
private val TAG = JsRegex("<[^>]+>", "g")
private val ENTITY = JsRegex("""&(#x?[0-9a-f]+|\w+);""", "gi")
private val SPACE = JsRegex("""\s+""", "g")
private val OUTER_SPACE = JsRegex("""^\s+|\s+$""", "g")
private val DIGITS = Regex("^[0-9]*")
private val HEX_DIGITS = Regex("^[0-9a-fA-F]*")

// The named entities a book's read-aloud text uses.
private val ENTITIES = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

/**
 * The read-aloud text the [source] names on the book's saved page [html]: its boxes' paragraphs, or those it picks,
 * each as plain text with its spaces run together, a blank line between them. A heading, box or paragraph that is not
 * there is refused.
 */
fun readAloudText(html: String, source: ReadAloudSource): String {
    val heading = JsRegex("""<h[1-6][^>]*\sid="${source.heading}"[^>]*>""").find(html)
        ?: throw IllegalArgumentException("No heading with id \"${source.heading}\"")
    val start = heading.range.last + 1
    val next = NEXT_HEADING.find(html.substring(start))?.range?.first
    val section = html.substring(start, if (next == null) html.length else start + next)
    val found = OPEN_TAG.findAll(section).filter { isReadAloudBox(it.groupValues[1], it.groupValues[2], source.heading) }
        .map { section.substring(it.range.last + 1).substringBefore("</${it.groupValues[1]}>") }.toList()
    val paragraphs = source.boxes.flatMap { index ->
        val box = found.getOrNull(index) ?: throw IllegalArgumentException("\"${source.heading}\" has no read-aloud box $index")
        PARAGRAPH.findAll(box).map { plainText(it.value) }.toList()
    }
    val chosen = source.paragraphs?.map { index ->
        paragraphs.getOrNull(index) ?: throw IllegalArgumentException("\"${source.heading}\" has no paragraph $index")
    } ?: paragraphs
    return chosen.joinToString("\n\n")
}

// A paragraph's words: its tags dropped, its entities decoded and its spaces run together into one.
private fun plainText(html: String): String {
    val untagged = TAG.replace(html, "")
    val decoded = ENTITY.replace(untagged) { match ->
        val code = match.groupValues[1]
        if (code.startsWith("#")) {
            val hex = code.getOrNull(1)?.lowercaseChar() == 'x'
            val digits = if (hex) HEX_DIGITS.find(code.substring(2))?.value.orEmpty() else DIGITS.find(code.substring(1))?.value.orEmpty()
            val point = digits.toIntOrNull(if (hex) 16 else 10) ?: throw IllegalArgumentException("Invalid code point &$code;")
            String(Character.toChars(point))
        } else {
            ENTITIES[code] ?: throw IllegalArgumentException("Unknown entity &$code;")
        }
    }
    return OUTER_SPACE.replace(SPACE.replace(decoded, " "), "")
}
