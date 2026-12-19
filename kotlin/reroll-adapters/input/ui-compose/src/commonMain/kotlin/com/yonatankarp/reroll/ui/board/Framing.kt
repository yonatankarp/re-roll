package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Battle

/**
 * How a board of [columns] by [rows] squares sits in a [frame], in pixels: fitted whole, or zoomed in and moved about
 * under it. A square is never drawn smaller than fitted, nor larger than [Battle.MOST_ZOOM] times that or the [least]
 * a finger can take, whichever is larger; and the board is never moved off the frame, a board narrower or shorter than
 * the frame standing in its middle.
 */
data class Framing(val frame: Size, val columns: Int, val rows: Int, val least: Float) {
    /** The side of a square with the whole board in the frame. */
    val fitted: Float = minOf(frame.width / columns, frame.height / rows)

    private val most: Float = maxOf(fitted * Battle.MOST_ZOOM, least)

    /** The whole board in the frame. */
    fun fit(): View = placed(fitted, Offset.Zero)

    /**
     * The board as a fight opens on it: fitted, unless its squares would be smaller than the [least] a finger can
     * take, when they are drawn that large with the square [on] in the middle of the frame, as far as the board goes.
     */
    fun opening(on: Combat.Square?): View {
        if (fitted >= least) return fit()
        val middle = on?.let { Offset(it.x + 0.5f, it.y + 0.5f) } ?: Offset(columns / 2f, rows / 2f)
        return placed(least, frame.center - middle * least)
    }

    /** [view] moved to put the square [on] in the middle of the frame, as far as the board goes. */
    fun centred(view: View, on: Combat.Square): View = placed(view.side, frame.center - Offset(on.x + 0.5f, on.y + 0.5f) * view.side)

    /**
     * [view], as the board was looked at in the framing [from], in this one: its squares as large as they were, as far as
     * this framing allows, with the point that stood in the middle of the frame in the middle again, as far as the board goes.
     */
    fun carried(view: View, from: Framing): View {
        val side = view.side.coerceIn(fitted, most)
        return placed(side, frame.center - (from.frame.center - view.offset) / view.side * side)
    }

    /** [view] moved the least that brings the whole of the square [on] into the frame, as far as the board goes. */
    fun kept(view: View, on: Combat.Square): View {
        val left = view.offset.x + on.x * view.side
        val top = view.offset.y + on.y * view.side
        return placed(view.side, view.offset + Offset(into(left, view.side, frame.width), into(top, view.side, frame.height)))
    }

    /** [view] zoomed [by] so much, the point [at] in the frame staying where it is. */
    fun zoomed(view: View, by: Float, at: Offset): View = zoomedTo(view, view.side * by, at)

    /** [view] zoomed in one notch, about the middle of the frame. */
    fun zoomedIn(view: View): View = zoomed(view, Battle.ZOOM_STEP, frame.center)

    /** [view] zoomed out one notch, about the middle of the frame. */
    fun zoomedOut(view: View): View = zoomedTo(view, view.side / Battle.ZOOM_STEP, frame.center)

    /** The square drawn under [point] in the frame as [view] places the board, none off the board. */
    fun squareAt(view: View, point: Offset): Combat.Square? {
        val x = kotlin.math.floor((point.x - view.offset.x) / view.side).toInt()
        val y = kotlin.math.floor((point.y - view.offset.y) / view.side).toInt()
        return if (x in 0..<columns && y in 0..<rows) Combat.Square(x, y) else null
    }

    /** [view] moved [by] so much, as a finger drags the map. */
    fun panned(view: View, by: Offset): View = placed(view.side, view.offset + by)

    /** Whether [view] can be zoomed in further. */
    fun zoomsIn(view: View): Boolean = view.side < most

    /** Whether [view] can be zoomed out further. */
    fun zoomsOut(view: View): Boolean = view.side > fitted

    // A side within a rounding error of fitted is fitted, so a notch out after a notch in comes back to it exactly.
    private fun zoomedTo(view: View, wanted: Float, at: Offset): View {
        val side = wanted.coerceIn(fitted, most).let { if (it < fitted * SNAP) fitted else it }
        val point = (at - view.offset) / view.side
        return placed(side, at - point * side)
    }

    private fun placed(side: Float, offset: Offset) = View(side, Offset(along(offset.x, side * columns, frame.width), along(offset.y, side * rows, frame.height)))

    // How far a square from [start], [side] long, must move to lie within a frame [frame] long: none where it already does.
    private fun into(start: Float, side: Float, frame: Float): Float = when {
        start < 0 -> -start
        start + side > frame -> frame - start - side
        else -> 0f
    }

    // A board longer than the frame keeps the frame covered; a shorter one stands in its middle.
    private fun along(offset: Float, board: Float, frame: Float): Float =
        if (board <= frame) (frame - board) / 2 else offset.coerceIn(frame - board, 0f)

    private companion object {
        /** How near fitted, as a share of it, a side counts as fitted: far finer than a notch, far coarser than rounding. */
        const val SNAP = 1.0001f
    }

    /** A board as drawn: each square [side] pixels, its top left corner at [offset] in the frame. */
    data class View(val side: Float, val offset: Offset)
}
