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
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LayoutModifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/**
 * A seal of ink with the number-row key that picks the [number]th of what it stands beside struck into it in the page's colour: 1 to 9, then
 * 0, − and = for the tenth to the twelfth. Past the twelfth, or with no number, the seal's place is kept empty so a
 * list's words stay in line. A [small] seal sits on a tile's corner. The disc grows round its key as the text does.
 * Where no key is named ([LocalKeyNames] null, as on a phone), no seal is drawn and its place is left to the words.
 */
@Composable
fun Seal(number: Int?, modifier: Modifier = Modifier, small: Boolean = false) {
    if (LocalKeyNames.current == null) return
    val size = if (small) Sizes.tileSeal else Sizes.seal
    val key = number?.let(::keyOf)
    if (key == null) {
        Box(modifier.size(size))
        return
    }
    val scheme = Palette
    Box(
        modifier.background(scheme.ink, CircleShape).round(size),
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            is Key.Typed -> {
                val style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium
                Text(key.digit, style = style.copy(color = scheme.parchment))
            }
            is Key.Drawn -> Icon(
                key.glyph.vector, key.said,
                Modifier.size(if (small) Sizes.keyGlyph else Sizes.icon), tint = scheme.parchment,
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

