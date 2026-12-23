package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Battlemap

/**
 * A map's ground as its file writes it, one string a row and one code a square: # a wall, ~ difficult terrain, h half
 * cover, t three-quarters cover, d Dim Light, x Darkness, w shallow water, W deep water, and . open ground (d and x are
 * open as far as walking and cover go too, and water as far as cover goes). Gives the squares each code [marks], and
 * everything wrong with how the rows are written, in the order it is checked.
 */
internal class MapRows private constructor(val marks: Battlemap.Marks, val findings: List<Finding>) {
    /** Something wrong with how a map's rows are written. */
    sealed interface Finding {
        /** The row at [row], counted from 0, uses a code that is none of # . ~ h t d x w W. */
        data class UnknownCode(val row: Int) : Finding

        data class WrongRowCount(val written: Int, val rows: Int) : Finding

        data class WrongRowLength(val row: Int, val written: Int, val columns: Int) : Finding
    }

    companion object {
        /** The [codes] written for a map [columns] by [rows] squares. */
        fun of(codes: List<String>, columns: Int, rows: Int): MapRows {
            val unknown = codes.withIndex().filterNot { (_, text) -> text.all { it in CODES } }.map { Finding.UnknownCode(it.index) }
            val count = listOfNotNull(Finding.WrongRowCount(codes.size, rows).takeIf { codes.size != rows })
            val lengths = codes.withIndex().filter { (_, text) -> text.length != columns }
                .map { (row, text) -> Finding.WrongRowLength(row, text.length, columns) }
            fun marked(code: Char) = codes.flatMapIndexed { y, text ->
                text.mapIndexedNotNull { x, cell -> if (cell == code) Square(x, y) else null }
            }.toSet()
            val marks = Battlemap.Marks(
                walls = marked('#'), difficult = marked('~'), half = marked('h'), threeQuarters = marked('t'),
                dim = marked('d'), dark = marked('x'), shallow = marked('w'), deep = marked('W'),
            )
            return MapRows(marks, unknown + count + lengths)
        }
    }
}

private const val CODES = "#.~htdxwW"
