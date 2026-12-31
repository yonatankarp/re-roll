package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import kotlin.math.roundToInt

/**
 * The square of a picture [width] by [height] pixels a token shows this face by, whole inside the picture: one that
 * would reach past an edge is moved in from it, and one larger than the picture's shorter side is as large as that side.
 */
internal fun Likeness.Face.squareIn(width: Int, height: Int): IntRect {
    val side = (size * width).roundToInt().coerceIn(1, minOf(width, height))
    fun start(middle: Double, room: Int): Int = (middle * room - side / 2.0).roundToInt().coerceIn(0, room - side)
    return IntRect(IntOffset(start(x, width), start(y, height)), IntSize(side, side))
}
