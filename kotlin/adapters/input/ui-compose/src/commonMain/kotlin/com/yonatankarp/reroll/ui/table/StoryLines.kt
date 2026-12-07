package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * What was told since the last answer, in order: each scene as it read, the first opened by a two-line drop cap in the
 * title face, as a Player's Handbook opens a section; and the rule system's words for what happened, smaller and in
 * italics, under the scene they came with.
 */
@Composable
fun StoryLines(lines: List<Line>, modifier: Modifier = Modifier) {
    val first = lines.indexOfFirst { it.kind == Line.Kind.Scene }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        lines.forEachIndexed { index, line ->
            when (line.kind) {
                Line.Kind.Scene -> if (index == first) Opening(line.text) else Text(line.text, style = MaterialTheme.typography.bodyLarge)
                Line.Kind.Event -> Text(line.text, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
        }
    }
}

/**
 * A scene's text opened by a drop cap: its first letter in the title face, two lines tall, and the first two lines set
 * beside it, the rest under them the page's full width. It is read out as the one text it is.
 */
@Composable
private fun Opening(text: String) {
    val body = MaterialTheme.typography.bodyLarge
    val cap = MaterialTheme.typography.displaySmall
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        val letter = text.take(1)
        val after = text.drop(1)
        val capWidth = with(density) { measurer.measure(letter, cap).size.width.toDp() } + Sizes.capGap
        val beside = measurer.measure(after, body, constraints = Constraints(maxWidth = constraints.maxWidth - with(density) { capWidth.roundToPx() }))
        val split = if (beside.lineCount > CAP_LINES) beside.getLineEnd(CAP_LINES - 1) else after.length
        Column {
            Row {
                Text(letter, Modifier.width(capWidth), style = cap)
                Text(after.take(split), style = body)
            }
            if (split < after.length) Text(after.drop(split).trimStart(), style = body)
        }
    }
}

/** How many lines the drop cap stands beside. */
private const val CAP_LINES = 2
