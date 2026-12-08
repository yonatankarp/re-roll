package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.jvm.JvmInline
import kotlin.math.floor

/**
 * The picture a battle map is cropped from, as the fog of war counts what the party has seen: maps cropped from one
 * picture at one scale share its cells. [id] names the picture and its cell size, and [corner] is the cell of the
 * picture's grid that the map's own 0, 0 falls on.
 */
data class Picture(val id: Id, val corner: Square) {
    /** A picture at one cell size: a map drawn from it at another scale starts with nothing seen. */
    @JvmInline
    value class Id(private val name: String) {
        override fun toString(): String = name
    }

    /** The part of the picture, in its pixels, that a map shows: from [x], [y], [width] by [height]. */
    data class Crop(val x: Int, val y: Int, val width: Int, val height: Int) {
        init {
            require(x >= 0 && y >= 0) { "A crop starts inside its picture, not at $x, $y" }
            require(width >= 1 && height >= 1) { "A crop is at least 1 by 1, not $width by $height" }
        }
    }

    companion object {
        /**
         * Where a map of [columns] by [rows] cropped from [image] by [crop] lies on that picture's grid: its cell is
         * the crop over the squares, rounded to the nearest pixel with a half going up, and so is where the crop starts
         * in cells.
         */
        fun of(image: String, crop: Crop, columns: Int, rows: Int): Picture {
            require(columns >= 1 && rows >= 1) { "A map has at least one square each way" }
            val width = crop.width.toDouble() / columns
            val height = crop.height.toDouble() / rows
            return Picture(
                Id("$image@${rounded(width)}x${rounded(height)}"),
                Square(rounded(crop.x / width), rounded(crop.y / height)),
            )
        }

        private fun rounded(value: Double): Int = floor(value + HALF).toInt()

        private const val HALF = 0.5
    }
}
