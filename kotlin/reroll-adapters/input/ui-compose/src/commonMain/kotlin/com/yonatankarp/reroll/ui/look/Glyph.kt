package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * The book's drawn icons, of one family: lines of one [weight] with round caps and joins on a grid of [width] by
 * [height], and a filled shape only where the ornament is one. Each is tinted where it is drawn.
 */
enum class Glyph(
    private val width: Float,
    private val height: Float,
    private val weight: Float,
    private val lines: List<String>,
    private val shapes: List<String>,
) {
    /** A check: something done, such as the game saved. */
    Check(24f, 24f, 1.75f, listOf("M5 12.5l4.5 4.5L19 7.5"), emptyList()),

    /** The fleuron at the middle of a divider: a heart on a stem between two scrolls. */
    Fleuron(
        48f, 24f, 1.25f,
        lines = listOf(
            "M24 11.5V6.5",
            "M17.5 13.5c-3 1.6-6.4 1.2-7.6-1.1-.9-1.7.4-3.5 2.1-3.1 1.3.3 1.6 1.9.6 2.5",
            "M30.5 13.5c3 1.6 6.4 1.2 7.6-1.1.9-1.7-.4-3.5-2.1-3.1-1.3.3-1.6 1.9-.6 2.5",
        ),
        shapes = listOf(
            "M24 23c-3.2-2.6-6.4-5.4-6.4-9.2 0-2.6 1.9-4.2 3.9-4.2 1.3 0 2.1.8 2.5 1.7.4-.9 1.2-1.7 2.5-1.7 2 0 3.9 1.6 3.9 4.2 0 3.8-3.2 6.6-6.4 9.2z",
            "M22.6 5a1.4 1.4 0 1 0 2.8 0a1.4 1.4 0 1 0 -2.8 0z",
            "M3.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
            "M42.5 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
        ),
    ),
    ;

    /** The icon, drawn in black for its tint to colour. */
    val vector: ImageVector by lazy {
        val builder = ImageVector.Builder(name, width.dp, height.dp, width, height)
        lines.forEach {
            builder.addPath(
                addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = weight,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
        shapes.forEach { builder.addPath(addPathNodes(it), fill = SolidColor(Color.Black)) }
        builder.build()
    }
}
