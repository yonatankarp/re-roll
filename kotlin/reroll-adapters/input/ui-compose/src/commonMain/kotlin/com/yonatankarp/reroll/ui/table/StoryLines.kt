package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
 * [phone], the first opened by a two-line drop cap in the title face, as a Player's Handbook opens a section; and the
 * rule system's words for what happened, in small capitals, under the scene they came with.
 */
@Composable
fun StoryLines(lines: List<Line>, phone: Boolean, modifier: Modifier = Modifier) {
    val first = lines.indexOfFirst { it.kind == Line.Kind.Scene }
    val story = if (phone) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        lines.forEachIndexed { index, line ->
            when (line.kind) {
                Line.Kind.Scene -> if (index == first) Opening(line.text, story) else Text(line.text, style = story)
                Line.Kind.Event -> Text(line.text, style = MaterialTheme.typography.titleSmall, color = Palette.muted)
            }
        }
    }
}

/**
 * A scene's text, in [body], opened by a drop cap: its first letter ([capOf]) in the title face, two lines tall, and the
 * first two lines set beside it, the rest under them the page's full width. A scene that takes fewer lines beside the
 * cap than it spans stands on the cap's baseline instead, a raised initial, so its first word reads as one and its line
 * does not hang at the cap's top. It is read out as the one text it is.
 */
@Composable
private fun Opening(text: String, body: TextStyle) {
    val cap = MaterialTheme.typography.displaySmall
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        val letter = capOf(text)
        val after = text.drop(letter.length)
        val capWidth = with(density) { measurer.measure(letter, cap).size.width.toDp() } + Sizes.capGap
        val beside = measurer.measure(after, body, constraints = Constraints(maxWidth = constraints.maxWidth - with(density) { capWidth.roundToPx() }))
        val split = if (beside.lineCount > CAP_LINES) beside.getLineEnd(CAP_LINES - 1) else after.length
        val raised = beside.lineCount < CAP_LINES
        Column {
            Row {
                Text(letter, Modifier.width(capWidth).then(if (raised) Modifier.alignByBaseline() else Modifier), style = cap)
                Text(after.take(split), if (raised) Modifier.alignByBaseline() else Modifier, style = body)
            }
            if (split < after.length) Text(after.drop(split).trimStart(), style = body)
        }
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

/** How many lines the drop cap stands beside. */
private const val CAP_LINES = 2
