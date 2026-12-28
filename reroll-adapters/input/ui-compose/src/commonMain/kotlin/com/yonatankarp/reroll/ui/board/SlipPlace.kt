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

/**
 * Where a [slip] telling what the square [spot] gives stands in a [frame] as [view] draws the board, clear of what it must
 * never cover ([never], such as the zoom buttons) and of the tokens on the squares [taken] where there is room: the first side of the square,
 * over it, under it, left of it, right of it, where it lies inside the frame and covers none of them; else the first that
 * covers none it must never cover; else over it or under it as [slipBelow] says.
 */
internal fun slipPlace(spot: Combat.Square, view: Framing.View, frame: Size, slip: Size, taken: Collection<Combat.Square>, never: List<Rect>): Rect {
    val sides = sidesOf(spot, view, frame, slip)
    val tokens = taken.map { Rect(view.corner(it), Size(view.side, view.side)) }
    fun clearOf(covered: List<Rect>) = sides.firstOrNull { side -> covered.none(side::overlaps) }
    return clearOf(never + tokens) ?: clearOf(never) ?: slipAt(spot, view, slip, slipBelow(spot, view, frame, slip, taken), frame.width)
}

/**
 * The places beside the square [spot] a [slip] can stand inside a [frame], in the order they are tried: over it and under
 * it, moved in from the frame's sides, then left of it and right of it, its middle level with the square's as far as the
 * frame lets it.
 */
private fun sidesOf(spot: Combat.Square, view: Framing.View, frame: Size, slip: Size): List<Rect> {
    val corner = view.corner(spot)
    val level = (corner.y + view.side / 2 - slip.height / 2).coerceAtMost(frame.height - slip.height).coerceAtLeast(0f)
    val beside = listOf(corner.x - slip.width, corner.x + view.side).map { left -> Rect(left, level, left + slip.width, level + slip.height) }
    return (listOf(false, true).map { slipAt(spot, view, slip, it, frame.width) } + beside)
        .filter { it.left >= 0f && it.top >= 0f && it.right <= frame.width && it.bottom <= frame.height }
}
