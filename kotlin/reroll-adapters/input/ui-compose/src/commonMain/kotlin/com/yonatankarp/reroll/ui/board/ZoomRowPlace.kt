package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat

/**
 * Where a touch board's row of zoom buttons, [row] large and [inset] in from the edges of its [frame], stands as [view]
 * draws the board: in the first of its corners, bottom right, top right, bottom left, top left, that covers none of
 * [squares], such as the fighters', nor what else is [shown] over the board, a slip or a button; where each covers one, at the foot, or at the head while the square [picked] is in the lower half,
 * so it never covers the fighter picked.
 */
internal fun zoomRowAt(frame: Size, row: Size, inset: Float, view: Framing.View, squares: List<Combat.Square>, picked: Combat.Square?, shown: List<Rect> = emptyList()): Alignment {
    val covered = squares.map { Rect(view.corner(it), Size(view.side, view.side)) } + shown
    val clear = CORNERS.firstOrNull { (_, end, bottom) ->
        val left = if (end) frame.width - inset - row.width else inset
        val top = if (bottom) frame.height - inset - row.height else inset
        val place = Rect(left, top, left + row.width, top + row.height)
        covered.none(place::overlaps)
    }
    if (clear != null) return clear.first
    val low = picked != null && view.offset.y + (picked.y + 0.5f) * view.side > frame.height / 2
    return if (low) Alignment.TopEnd else Alignment.BottomEnd
}

/** The board's corners in the order the row is tried in: each with whether it is at the end and at the foot. */
private val CORNERS = listOf(
    Triple(Alignment.BottomEnd, true, true),
    Triple(Alignment.TopEnd, true, false),
    Triple(Alignment.BottomStart, false, true),
    Triple(Alignment.TopStart, false, false),
)
