package com.yonatankarp.reroll.importer.library

import com.yonatankarp.reroll.application.port.input.library.withoutReadAloudMarks
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.page.trimmed

/** A section of a library as read back: its Markdown [text] and its heading's [anchor] or "". */
class LibrarySection(val text: String, val anchor: String)

private val ampersand = JsRegex("&", "g")
private val lessThan = JsRegex("<", "g")
private val greaterThan = JsRegex(">", "g")
private val bold = JsRegex("""\*\*([^*]+?)\*\*""", "g")
private val italics = JsRegex("""\*([^*\s][^*]*?)\*""", "g")

// A footnote's mark opens its cell with a star that no emphasis closes: "*Half for a *Hush* potion".
private val cellItalics = JsRegex("""\*([^*\s](?:[^*]*?[^*\s])?)\*""", "g")
private val outerPipes = JsRegex("""^\|\s?|\s?\|$""", "g")
private val cellBorder = JsRegex("""\s?(?<!\\)\|\s?""")
private val escapedPipe = JsRegex("""\\\|""", "g")
private val blockGap = JsRegex("""\n\n+""")
private val quoteMark = JsRegex("^> ?", "gm")
private val listItem = JsRegex("""^(-|1\.) (.*)$""", "s")
private val headingLine = JsRegex("""^(#{1,6}) (.*)$""")
private val tableRule = JsRegex("""^\|( --- \|)+$""")
private val boldLine = JsRegex("""^\*\*([^*]+)\*\*$""")

private fun escapeHtml(text: String): String =
    greaterThan.replace(lessThan.replace(ampersand.replace(text, "&amp;"), "&lt;"), "&gt;")

private fun inline(text: String, emphasis: JsRegex = italics): String =
    emphasis.replace(bold.replace(escapeHtml(text), "<strong>$1</strong>"), "<em>$1</em>")

private fun cellsOf(line: String): List<String> =
    cellBorder.split(outerPipes.replace(line, "")).map { it.orEmpty() }.map { inline(escapedPipe.replace(it, "|"), cellItalics) }

/**
 * A book's page again from its library's [sections], for a book whose saved page is gone: its headings (the first of
 * each section with its anchor, one right above a table marked as the table's title), paragraphs, lists and tables
 * under their bold captions, each caption kept as its paragraph too, come back; a stat block's or a sidebar's look does
 * not.
 */
fun libraryHtml(title: String, sections: List<LibrarySection>): String {
    val out = mutableListOf("<html><head><title>${escapeHtml(title)}</title></head><body>")
    for (section in sections) {
        val blocks = blockGap.split(trimmed(withoutReadAloudMarks(section.text))).map { it.orEmpty() }.map { quoteMark.replace(it, "") }
        var list: String? = null
        var caption = ""
        blocks.forEachIndexed { at, block ->
            val item = listItem.find(block)
            val kind = item?.let { if (it.groupValues[1] == "-") "ul" else "ol" }
            if (list != null && kind != list) out += "</$list>"
            if (kind != null && kind != list) out += "<$kind>"
            list = kind
            if (item != null) {
                out += "<li>${inline(item.groupValues[2])}</li>"
                return@forEachIndexed
            }
            val nextIsTable = blocks.getOrNull(at + 1)?.startsWith("|") == true
            val heading = headingLine.find(block)
            if (heading != null) {
                val level = heading.groupValues[1].length
                val id = if (at == 0 && section.anchor.isNotEmpty()) " id=\"${escapeHtml(section.anchor)}\"" else ""
                // A heading right above a table is the table's title, as the book's own styling marks it.
                val label = if (nextIsTable) " class=\"Table-Title\"" else ""
                out += "<h$level$id$label>${inline(heading.groupValues[2])}</h$level>"
                return@forEachIndexed
            }
            val lines = block.split("\n")
            if (lines.size > 1 && tableRule.test(lines[1])) {
                out += "<table>"
                out += if (caption.isNotEmpty()) "<caption>$caption</caption>" else ""
                out += "<tr>${cellsOf(lines[0]).joinToString("") { "<th>$it</th>" }}</tr>"
                lines.drop(2).forEach { row -> out += "<tr>${cellsOf(row).joinToString("") { "<td>$it</td>" }}</tr>" }
                out += "</table>"
                caption = ""
                return@forEachIndexed
            }
            // A bold line right above a table is its caption, and it stays in the text as the line printed above it.
            val captionLine = boldLine.find(block)
            if (captionLine != null && nextIsTable) caption = inline(captionLine.groupValues[1])
            out += "<p>${inline(block)}</p>"
        }
        list?.let { out += "</$it>" }
    }
    return (out + "</body></html>").filter { it.isNotEmpty() }.joinToString("\n")
}
