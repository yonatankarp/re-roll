package com.yonatankarp.reroll.ui.print

/** Where a [piece] of a printed sheet goes: on which [page], in which [column], and how far down from its top ([top]). */
internal data class Placed(val page: Int, val column: Column, val top: Int, val piece: Piece) {
    /** Where on a page a piece stands. */
    enum class Column { Across, Left, Right }

    /** A piece of a [Part], named by the part's place among the sheet's ([part]). */
    sealed interface Piece {
        val part: Int

        /** A part across both columns, whole. */
        data class Whole(override val part: Int) : Piece

        /** A section's heading, [continued] where it heads the rest of a section broken at a column's end. */
        data class Heading(override val part: Int, val continued: Boolean) : Piece

        /** A section's row, the [row]th. */
        data class Row(override val part: Int, val row: Int) : Piece
    }
}
