package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * What was told since the last answer, in order: each scene as it read, in the story's type, a size smaller on a
 * [phone], the first opened by a raised initial in the title face, as a Player's Handbook opens a section; and the
 * rule system's words for what happened, in bold sans, under the scene they came with. Where the page cannot spare the
 * initial's rise over the first line, the scene opens plainly instead ([raised] false).
 */
@Composable
fun StoryLines(lines: List<Line>, phone: Boolean, modifier: Modifier = Modifier, raised: Boolean = true) {
    val first = lines.indexOfFirst { it.kind == Line.Kind.Scene }
    val story = if (phone) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        lines.forEachIndexed { index, line ->
            when (line.kind) {
                Line.Kind.Scene -> if (index == first && raised) Opening(line.text, story) else Text(line.text, style = story)
                Line.Kind.Event -> Text(line.text, style = MaterialTheme.typography.titleSmall, color = Palette.muted)
            }
        }
    }
}

/**
 * A scene's text, in [body], opened by a raised initial: its first letter ([capOf]) in the title face, the first line
 * set beside it standing on its baseline, as the owner reads a Player's Handbook page, and the rest under them the
 * page's full width. The split is measured at the page's width, so it holds at every text size, and the height it
 * takes is told to whoever asks ahead. It is read out as the one text it is. The letter stands no further from its word
 * than the face sets it.
 */
@Composable
private fun Opening(text: String, body: TextStyle) {
    val cap = MaterialTheme.typography.displaySmall
    val measurer = rememberTextMeasurer()
    val ink = body.color.takeOrElse { LocalContentColor.current }
    val letterInk = cap.color.takeOrElse { ink }
    val opening = { width: Int -> OpeningLayout.of(measurer, text, body, cap, width) }
    Layout(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics { this.text = AnnotatedString(text) }.drawWithCache {
            val laid = opening(size.width.toInt())
            onDrawBehind { laid.draw(this, letterInk, ink) }
        },
        measurePolicy = object : MeasurePolicy {
            override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult =
                layout(constraints.maxWidth, opening(constraints.maxWidth).height.coerceIn(constraints.minHeight, constraints.maxHeight)) {}

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = opening(width).height

            override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = opening(width).height

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
                measurer.measure(text, body).size.width

            override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
                measurer.measure(capOf(text), cap).size.width
        },
    )
}

/**
 * How much taller the first scene of [lines] stands opened by its raised initial than set plainly, at a width in
 * pixels, as [Opening] lays it out; nothing where no scene opens them.
 */
@Composable
fun openingRise(lines: List<Line>, phone: Boolean): (Int) -> Int {
    val scene = lines.firstOrNull { it.kind == Line.Kind.Scene } ?: return { 0 }
    val body = if (phone) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge
    val cap = MaterialTheme.typography.displaySmall
    val measurer = rememberTextMeasurer()
    return { width ->
        val raised = OpeningLayout.of(measurer, scene.text, body, cap, width).height
        val plain = measurer.measure(scene.text, body, constraints = Constraints(maxWidth = width.coerceAtLeast(0))).size.height
        (raised - plain).coerceAtLeast(0)
    }
}

/**
 * What of [text] its drop cap takes: the first letter, with the punctuation before it (an opening quote or bracket, an
 * ellipsis) and the marks after it that belong to it (a combining accent, an emoji's variation), as a printed page
 * sets a first letter; never half a character.
 */
internal fun capOf(text: String): String {
    var end = 0
    while (end < text.length && text[end].category in OPENING_PUNCTUATION) end++
    if (end < text.length) end += if (text[end].isHighSurrogate() && end + 1 < text.length) 2 else 1
    while (end < text.length && text[end].category in MARKS) end++
    return text.take(end)
}

/** The punctuation a first letter takes with it from before it. */
private val OPENING_PUNCTUATION = setOf(
    CharCategory.START_PUNCTUATION,
    CharCategory.END_PUNCTUATION,
    CharCategory.INITIAL_QUOTE_PUNCTUATION,
    CharCategory.FINAL_QUOTE_PUNCTUATION,
    CharCategory.OTHER_PUNCTUATION,
)

/** The marks that sit on the letter before them. */
private val MARKS = setOf(CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK, CharCategory.ENCLOSING_MARK)
