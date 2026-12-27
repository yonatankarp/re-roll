package com.yonatankarp.reroll.importer.page

/** A piece of a saved page's text, in the order the page holds them. */
sealed interface Block {
    /** A heading of [level] 1 to 6, with its [id] in the page or "". */
    data class Heading(val level: Int, val id: String, val text: String) : Block

    /** A paragraph, [quote] where it stands in a read-aloud box or a sidebar, [readAloud] where that box is read aloud. */
    data class Paragraph(val text: String, val quote: Boolean, val readAloud: Boolean = false) : Block

    /** A list's item, its [text] starting with its marker (`-`, or `1.` in a numbered list). */
    data class ListItem(val text: String, val quote: Boolean, val readAloud: Boolean = false) : Block

    /** A table: its [caption], or "", and its rows of cells. */
    data class Table(val caption: String, val rows: List<List<String>>, val quote: Boolean, val readAloud: Boolean = false) : Block
}
