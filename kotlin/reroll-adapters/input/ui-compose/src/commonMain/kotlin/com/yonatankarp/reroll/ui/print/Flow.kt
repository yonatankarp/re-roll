package com.yonatankarp.reroll.ui.print

import com.yonatankarp.reroll.ui.print.Placed.Column
import com.yonatankarp.reroll.ui.print.Placed.Piece

/**
 * [parts] laid out, in their order, on pages whose columns are [height] tall, with [gap] after each part. A part across
 * both columns starts below whatever stands above it, or on a new page where it does not fit, and the columns start
 * below it. Sections flow down the left column, then the right, then on to the next page's, each broken only between
 * two rows. Where what is left would fill no more than the two columns below the parts across, a new section starts in
 * the right column once the left holds half of it, so the two come out about even.
 */
internal fun flow(parts: List<Part>, height: Int, gap: Int): List<Placed> {
    val placed = mutableListOf<Placed>()
    var page = 0
    var band = 0
    var left = 0
    var right = 0
    var column = Column.Left
    var balance = height
    fun used() = if (column == Column.Left) left else right
    fun advance(by: Int) {
        if (column == Column.Left) left += by else right += by
    }
    fun rebalance(from: Int) {
        val rest = parts.drop(from).takeWhile { it is Part.Run }.sumOf { if (it is Part.Run) it.heading + it.rows.sum() + gap else 0 }
        balance = if (rest <= 2 * (height - band)) band + rest / 2 else height
    }
    fun turn(from: Int) {
        if (column == Column.Left) {
            column = Column.Right
            right = maxOf(right, band)
        } else {
            page++
            band = 0
            left = 0
            right = 0
            column = Column.Left
            rebalance(from)
        }
    }
    rebalance(0)
    parts.forEachIndexed { index, part ->
        when (part) {
            is Part.Across -> {
                var top = maxOf(left, right)
                if (top > 0 && top + part.height > height) {
                    page++
                    top = 0
                }
                placed += Placed(page, Column.Across, top, Piece.Whole(index))
                band = top + part.height + gap
                left = band
                right = band
                column = Column.Left
                rebalance(index + 1)
            }
            is Part.Run -> if (part.rows.isNotEmpty()) {
                if (column == Column.Left && left > band && left >= balance) turn(index)
                var row = 0
                while (row < part.rows.size) {
                    // A heading and its first row that do not fit go to the next column, unless it is a page's empty
                    // column and they never would: a row is never cut by the page's end, below the band as anywhere.
                    if (used() + part.heading + part.rows[row] > height && used() > 0) {
                        turn(index)
                        continue
                    }
                    placed += Placed(page, column, used(), Piece.Heading(index, continued = row > 0))
                    advance(part.heading)
                    do {
                        placed += Placed(page, column, used(), Piece.Row(index, row))
                        advance(part.rows[row])
                        row++
                    } while (row < part.rows.size && used() + part.rows[row] <= height)
                    if (row < part.rows.size) turn(index)
                }
                advance(gap)
            }
        }
    }
    return placed
}
