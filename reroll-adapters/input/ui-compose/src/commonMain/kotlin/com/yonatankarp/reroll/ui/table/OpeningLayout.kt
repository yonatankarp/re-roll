package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * A scene's opening laid out at one width: its raised [letter], the [first] line beside it on one baseline, and the
 * [rest] under them; [height] is all it takes.
 */
internal class OpeningLayout private constructor(
    private val letter: TextLayoutResult,
    private val first: TextLayoutResult,
    private val rest: TextLayoutResult?,
    private val above: Float,
    private val row: Int,
) {
    val height: Int get() = row + (rest?.size?.height ?: 0)

    /** Draws it, the letter in [letterInk] at the start and the lines in [ink], the first beside it on one baseline. */
    fun draw(scope: DrawScope, letterInk: Color, ink: Color) {
        scope.drawText(letter, letterInk, Offset(0f, above - letter.firstBaseline))
        scope.drawText(first, ink, Offset(letter.size.width.toFloat(), above - first.firstBaseline))
        rest?.let { scope.drawText(it, ink, Offset(0f, row.toFloat())) }
    }

    companion object {
        /** [text] opened by its raised initial in [cap], the rest in [body], laid out [width] pixels wide. */
        fun of(measurer: TextMeasurer, text: String, body: TextStyle, cap: TextStyle, width: Int): OpeningLayout {
            val initial = capOf(text)
            val after = text.drop(initial.length)
            val letter = measurer.measure(initial, cap)
            val beside = Constraints(maxWidth = (width - letter.size.width).coerceAtLeast(0))
            val split = measurer.measure(after, body, constraints = beside).getLineEnd(0)
            val first = measurer.measure(after.take(split), body, constraints = beside)
            val rest = if (split < after.length) measurer.measure(after.drop(split).trimStart(), body, constraints = Constraints(maxWidth = width.coerceAtLeast(0))) else null
            val above = maxOf(letter.firstBaseline, first.firstBaseline)
            val below = maxOf(letter.size.height - letter.firstBaseline, first.size.height - first.firstBaseline)
            return OpeningLayout(letter, first, rest, above, (above + below).roundToInt())
        }
    }
}
