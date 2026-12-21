package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A wax seal with the number-row key that picks the [number]th of what it stands beside struck into it: 1 to 9, then
 * 0, − and = for the tenth to the twelfth. Past the twelfth, or with no number, the seal's place is kept empty so a
 * list's words stay in line. A [small] seal sits on a tile's corner. The disc grows round its key as the text does.
 */
@Composable
fun Seal(number: Int?, modifier: Modifier = Modifier, small: Boolean = false) {
    val size = if (small) Sizes.tileSeal else Sizes.seal
    val key = number?.let(::keyOf)
    if (key == null) {
        Box(modifier.size(size))
        return
    }
    val scheme = Palette
    val wax = Brush.radialGradient(
        0f to scheme.waxLight, WAX_MIDDLE to scheme.wax, 1f to scheme.waxDeep,
        center = Offset(SEAL_LIGHT_X, SEAL_LIGHT_Y), radius = SEAL_RADIUS,
    )
    Box(
        modifier.shadow(1.dp, CircleShape, ambientColor = scheme.shade, spotColor = scheme.shade).background(wax, CircleShape).round(size),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            is Key.Typed -> {
                val style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium
                Text(key.digit, style = style.copy(color = scheme.accentInk, shadow = Shadow(scheme.waxDeep, Offset(0f, 1f))))
            }
            is Key.Drawn -> Icon(
                key.glyph.vector, key.said,
                Modifier.size(if (small) Sizes.keyGlyph else Sizes.icon), tint = scheme.accentInk,
            )
        }
    }
}

/** The number-row key that picks the [number]th thing, from the first to the twelfth, or none past them. */
internal fun keyOf(number: Int): Key? = when (number) {
    in 1..9 -> Key.Typed(number.toString())
    10 -> Key.Typed("0")
    11 -> Key.Drawn(Glyph.Minus, "−")
    12 -> Key.Drawn(Glyph.Equals, "=")
    else -> null
}

/** A key struck into a seal: a [digit] in the title face, or a key [drawn][Drawn] as its glyph, read out as [Drawn.said]. */
internal sealed interface Key {
    data class Typed(val digit: String) : Key
    data class Drawn(val glyph: Glyph, val said: String) : Key
}

/** At least [least] either way, square, its content in the middle, so a round seal stays round as its numeral grows. */
private fun Modifier.round(least: Dp): Modifier = this then Round(least)

// Its intrinsic sizes are its side too, so a list that asks how tall its rows want to be is told the seal's own side,
// never the width it was offered.
private data class Round(val least: Dp) : LayoutModifier {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placed = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val side = maxOf(placed.width, placed.height, least.roundToPx())
        return layout(side, side) { placed.place((side - placed.width) / 2, (side - placed.height) / 2) }
    }

    private fun IntrinsicMeasureScope.side(measurable: IntrinsicMeasurable): Int =
        maxOf(measurable.maxIntrinsicWidth(Constraints.Infinity), measurable.maxIntrinsicHeight(Constraints.Infinity), least.roundToPx())

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = side(measurable)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int) = side(measurable)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = side(measurable)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int) = side(measurable)
}

// The light falls on the wax from its upper left; the radius reaches past its far edge, so the shade gathers there.
private const val WAX_MIDDLE = 0.58f
private const val SEAL_LIGHT_X = 30f
private const val SEAL_LIGHT_Y = 24f
private const val SEAL_RADIUS = 60f
