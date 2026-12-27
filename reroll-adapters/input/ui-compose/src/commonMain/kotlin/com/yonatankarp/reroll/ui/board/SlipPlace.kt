package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat

/**
 * Whether the [slip] telling what the square [spot] gives stands under the square rather than over it, as [view] draws
 * a board in a [frame]: under it where over it the frame's top would cut it off, or where over it it would cover a token
 * on the squares [taken] while under it it covers none and fits in the frame.
 */
internal fun slipBelow(spot: Combat.Square, view: Framing.View, frame: Size, slip: Size, taken: Collection<Combat.Square>): Boolean {
    if (view.corner(spot).y - slip.height < 0) return true
    val over = slipAt(spot, view, slip, below = false, frame.width)
    val under = slipAt(spot, view, slip, below = true, frame.width)
    val tokens = taken.map { Rect(view.corner(it), Size(view.side, view.side)) }
    return tokens.any(over::overlaps) && tokens.none(under::overlaps) && under.bottom <= frame.height
}

/**
 * Where a [slip] telling what the square [spot] gives stands as [view] draws the board: over the middle of its top edge,
 * or under its bottom edge where it stands [below], moved in from the sides to stay inside a frame [frameWidth] across.
 */
internal fun slipAt(spot: Combat.Square, view: Framing.View, slip: Size, below: Boolean, frameWidth: Float): Rect {
    val corner = view.corner(spot)
    val left = (corner.x + view.side / 2 - slip.width / 2).coerceAtMost(frameWidth - slip.width).coerceAtLeast(0f)
    val top = if (below) corner.y + view.side else corner.y - slip.height
    return Rect(left, top, left + slip.width, top + slip.height)
}
