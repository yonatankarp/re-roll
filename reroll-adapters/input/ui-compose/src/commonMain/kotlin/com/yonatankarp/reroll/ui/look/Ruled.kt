package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A ruled page: its rules are as far apart as a line of what it reads ([Typography.bodyLarge]'s line height), so they
 * grow with the text size, and each lies [RULE_DEPTH] of the way down its line. What is written on it is set with
 * [ruled] styles and laid with [onRule], one under the other with no space between or a whole line's ([rulePx]), so
 * every baseline sits on a rule.
 */
object Ruled {
    /** How far apart the rules are, in whole pixels so they never drift from the lines written on them. */
    @Composable
    fun rulePx(): Int = with(LocalDensity.current) { MaterialTheme.typography.bodyLarge.lineHeight.toPx().roundToInt() }

    /** Where the rule of the line from [top] down lies, for a page's rules [spacing] apart. */
    internal fun ruleIn(top: Int, spacing: Int): Int = top + (spacing * RULE_DEPTH).roundToInt()

    /** How far down the line the rule lies: about where a line of reading's baseline falls. */
    private const val RULE_DEPTH = 0.75f
}

/** The page's rules, [Ruled.rulePx] apart, drawn in the faint band across the whole of what it covers. */
@Composable
fun Modifier.ruled(): Modifier {
    val spacing = Ruled.rulePx()
    val colour = Palette.band
    return testTag(RULED_PAGE).drawBehind {
        val line = Sizes.line.toPx()
        var top = 0
        while (top < size.height) {
            // Just above the baseline, so the rule fills whole pixels under the letters.
            val y = Ruled.ruleIn(top, spacing) - line / 2
            drawLine(colour, Offset(0f, y), Offset(size.width, y), line)
            top += spacing
        }
    }
}

/**
 * Lays what it is on with its first baseline on the nearest rule, moved at most half a line up or down, and takes
 * whole lines, so what comes under it starts on a line too.
 */
@Composable
fun Modifier.onRule(): Modifier {
    val spacing = Ruled.rulePx()
    return layout { measurable, constraints ->
        val placed = measurable.measure(constraints)
        val baseline = placed[FirstBaseline].takeIf { it != AlignmentLine.Unspecified }
        val below = baseline?.let { ((Ruled.ruleIn(0, spacing) - it) % spacing + spacing) % spacing } ?: 0
        // A baseline a little under its rule goes up to it, not down a whole line.
        val down = if (below > spacing / 2) below - spacing else below
        val lines = maxOf(1, ceil((down + placed.height) / spacing.toFloat()).toInt())
        layout(placed.width, lines * spacing) { placed.place(0, down) }
    }
}

/**
 * [style] for a ruled page: its lines a whole number of the page's lines apart, as few as its type fits in, so each
 * line after its first sits on a rule as well. Type is set in whole pixels, which can put lines a pixel off the height
 * asked for, so the height is nudged, measured, until the lines fall the page's lines apart.
 */
@Composable
fun ruled(style: TextStyle): TextStyle {
    val density = LocalDensity.current
    val spacing = Ruled.rulePx()
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(style, density, spacing, measurer) {
        val lines = maxOf(1, ceil(with(density) { style.fontSize.toPx() } / spacing).toInt())
        val apart = lines * spacing
        val set = { height: Float ->
            style.copy(
                lineHeight = with(density) { height.toSp() },
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None),
            )
        }
        NUDGES.map { set(apart + it) }.firstOrNull { tried ->
            val two = measurer.measure(TWO_LINES, tried, density = density)
            abs(two.getLineBaseline(1) - two.getLineBaseline(0) - apart) < EXACT
        } ?: set(apart.toFloat())
    }
}

/** How far a ruled style's line height is nudged from the page's, in turn, until its lines fall the page's apart. */
private val NUDGES = listOf(0f, -0.5f, 0.5f, -0.25f, 0.25f, -0.75f, 0.75f, -1f, 1f)

/** Two lines to measure how far apart a style sets its lines. */
private const val TWO_LINES = "Ag\nAg"

/** Close enough to a whole pixel to be on it. */
private const val EXACT = 0.01f

/** What a ruled page is found by. */
const val RULED_PAGE = "ruled page"
