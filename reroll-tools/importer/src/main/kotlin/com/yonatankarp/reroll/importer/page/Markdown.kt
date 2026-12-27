package com.yonatankarp.reroll.importer.page

import com.yonatankarp.reroll.application.port.input.library.READ_ALOUD_MARK

/**
 * [rows] as a Markdown table: the first row its head, every row as wide as the widest (at least one cell), the
 * cells a row lacks left empty.
 */
fun tableMarkdown(rows: List<List<String>>): String {
    val width = maxOf(1, rows.maxOfOrNull { it.size } ?: 0)
    fun line(row: List<String>): String = "| " + (0 until width).joinToString(" | ") { row.getOrElse(it) { "" } } + " |"
    val head = rows.firstOrNull().orEmpty()
    return (listOf(line(head), "|" + " --- |".repeat(width)) + rows.drop(1).map(::line)).joinToString("\n")
}

/**
 * [block] as Markdown: a heading with its #s, a table under its caption in bold, and each line of a quote after `> `,
 * a read-aloud box's quote opened by [READ_ALOUD_MARK].
 */
fun render(block: Block): String {
    fun quoted(text: String, quote: Boolean, readAloud: Boolean): String = when {
        !quote -> text
        else -> (if (readAloud) "$READ_ALOUD_MARK\n" else "") + text.split("\n").joinToString("\n") { "> $it" }
    }
    return when (block) {
        is Block.Heading -> "#".repeat(block.level) + " " + block.text
        is Block.Table -> {
            val body = listOf(
                if (block.caption.isNotEmpty()) "**${block.caption}**" else "",
                if (block.rows.isNotEmpty()) tableMarkdown(block.rows) else "",
            ).filter { it.isNotEmpty() }.joinToString("\n\n")
            quoted(body, block.quote, block.readAloud)
        }
        is Block.Paragraph -> quoted(block.text, block.quote, block.readAloud)
        is Block.ListItem -> quoted(block.text, block.quote, block.readAloud)
    }
}
