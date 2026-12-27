package com.yonatankarp.reroll.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.look.focusRing
import kotlin.math.roundToInt

/** The shorter way to this spot's square as a spot of its own, taken as the square is; none where there is no other way. */
internal val Combat.Board.Spot.shorterWay: Combat.Board.Spot?
    get() = shorter?.let { Combat.Board.Spot(square, it.answers, it.said, it.cost, it.route, spends = it.spends) }

/**
 * The button that takes the shorter way to [spot]'s square ([onTake]), a fingertip at least either way: its cost, the
 * hatch a square that gives a foe an Opportunity Attack is marked with, and how many it gives where more than one; read
 * out as the way is said. It stands beside the square as [view] places it, after it or else before it, clear of the
 * cost's [slip] and always inside the board's [frame].
 */
@Composable
internal fun ShorterWayButton(spot: Combat.Board.Spot, view: Framing.View, frame: Size, slip: Rect?, onTake: (Combat.Board.Spot) -> Unit) {
    val way = spot.shorter ?: return
    val presses = remember { MutableInteractionSource() }
    val focused by presses.collectIsFocusedAsState()
    val shape = MaterialTheme.shapes.small
    val take: () -> Unit = { spot.shorterWay?.let(onTake) }
    Row(
        Modifier
            .layout { measurable, constraints ->
                val button = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val at = shorterWayAt(view.corner(spot.square), view.side, Size(button.width.toFloat(), button.height.toFloat()), frame, slip)
                layout(button.width, button.height) { button.place(at.x.roundToInt(), at.y.roundToInt()) }
            }
            .testTag(SHORTER_WAY)
            .sizeIn(minWidth = Sizes.fingertip, minHeight = Sizes.fingertip)
            .focusRing(focused, shape, Palette.focus)
            .background(Palette.vellum, shape).border(Sizes.line, Palette.danger, shape)
            .clickable(presses, null, role = Role.Button) { take() }
            .clearAndSetSemantics {
                contentDescription = way.said
                role = Role.Button
                onClick {
                    take()
                    true
                }
            }
            .padding(horizontal = Sizes.near),
        horizontalArrangement = Arrangement.spacedBy(Sizes.near / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(way.cost, style = MaterialTheme.typography.titleSmall, color = Palette.ink)
        val colour = Palette.danger
        Canvas(Modifier.size(MARK)) {
            hatch(Offset.Zero, size.width, colour)
            drawRect(colour, style = Stroke(Sizes.line.toPx()))
        }
        way.times?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = Palette.ink) }
    }
}

/**
 * Where a [button] beside the square from [corner], [side] across, stands: after it, level with its middle, or before it
 * where after it would run past the [frame]'s edge; past the cost's [slip] where beside the square it would cover it,
 * and moved in to stay inside the frame either way.
 */
internal fun shorterWayAt(corner: Offset, side: Float, button: Size, frame: Size, slip: Rect? = null): Offset {
    val y = corner.y + side / 2 - button.height / 2
    val level = slip != null && slip.top < y + button.height && y < slip.bottom
    val after = if (level && slip.right > corner.x + side) slip.right else corner.x + side
    val before = if (level && slip.left < corner.x) slip.left - button.width else corner.x - button.width
    val x = if (after + button.width <= frame.width) after else before
    return Offset(x.coerceIn(0f, maxOf(0f, frame.width - button.width)), y.coerceIn(0f, maxOf(0f, frame.height - button.height)))
}

/**
 * Where the shorter way's button to [spot]'s square stands and how large it is, as [ShorterWayButton] lays it out with
 * its words measured by [measurer] in [style]; for what else on the board must keep clear of it.
 */
internal fun Density.shorterWayBox(spot: Combat.Board.Spot, view: Framing.View, frame: Size, slip: Rect?, measurer: TextMeasurer, style: TextStyle): Rect? {
    val way = spot.shorter ?: return null
    val words = measurer.measure(way.cost + way.times.orEmpty(), style).size
    val gaps = Sizes.near / 2 * (if (way.times != null) 2 else 1)
    val size = Size(
        maxOf(Sizes.fingertip.toPx(), words.width + (Sizes.near * 2 + MARK + gaps).toPx()),
        maxOf(Sizes.fingertip.toPx(), words.height.toFloat()),
    )
    return Rect(shorterWayAt(view.corner(spot.square), view.side, size, frame, slip), size)
}

/** How many Opportunity Attacks the way gives, told on its button only where it gives more than one. */
internal val Combat.Board.Spot.Way.times: String?
    get() = "×$provokes".takeIf { provokes > 1 }

/** The mark of the Opportunity Attack on the shorter way's button. */
private val MARK = Sizes.fingertip / 3

/** The tag the shorter way's button is found by in tests. */
internal const val SHORTER_WAY = "shorter way"
