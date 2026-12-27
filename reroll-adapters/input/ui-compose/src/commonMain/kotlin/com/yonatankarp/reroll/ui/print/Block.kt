package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.application.port.input.shown.Sheet

/** A block of a printed sheet: a section of rows, or a table. */
sealed interface Block {
    /** A section of the sheet as the game shows it, its rows listed or marked under its heading. */
    data class Section(val section: Sheet.Section) : Block

    /**
     * A table under its [title]: its [columns], each a head and its [Column.share] of the width, and its [lines], a
     * cell to each column.
     */
    data class Table(val title: String, val columns: List<Column>, val lines: List<List<String>>) : Block {
        /** A table's column, its [head] and how much of the table's width it takes against the others ([share]). */
        data class Column(val head: String, val share: Float)
    }
}
