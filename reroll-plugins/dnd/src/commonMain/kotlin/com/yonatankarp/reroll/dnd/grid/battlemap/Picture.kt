package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.jvm.JvmInline
import kotlin.math.floor

/**
 * The picture a battle map of [columns] by [rows] squares is cropped from: the [image] file as the battlemap names it
 * and the [crop] of it the map shows. As the fog of war counts what the party has seen, maps cropped from one picture
 * at one scale share its cells: [id] names the picture and its cell size, and [corner] is the cell of the picture's
 * grid that the map's own 0, 0 falls on. Built only by [of].
 */
class Picture private constructor(val image: String, val crop: Crop, val columns: Int, val rows: Int) {
    private val cellWidth = crop.width.toDouble() / columns

    private val cellHeight = crop.height.toDouble() / rows

    /** The picture at the map's cell size, the crop over the squares rounded to the nearest pixel with a half going up. */
    val id: Id = Id("$image@${rounded(cellWidth)}x${rounded(cellHeight)}")

    /** Where the crop starts, in cells of the map's size, each rounded to the nearest with a half going up. */
    val corner: Square = Square(rounded(crop.x / cellWidth), rounded(crop.y / cellHeight))

    override fun equals(other: Any?): Boolean = other is Picture && other.image == image && other.crop == crop &&
        other.columns == columns && other.rows == rows

    override fun hashCode(): Int = listOf(image, crop, columns, rows).hashCode()

    override fun toString(): String = "Picture(image=$image, crop=$crop, columns=$columns, rows=$rows)"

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
            require(image.isNotBlank()) { "A picture names its image" }
            require(columns >= 1 && rows >= 1) { "A map has at least one square each way" }
            return Picture(image, crop, columns, rows)
        }

        private fun rounded(value: Double): Int = floor(value + HALF).toInt()

        private const val HALF = 0.5
    }
}
