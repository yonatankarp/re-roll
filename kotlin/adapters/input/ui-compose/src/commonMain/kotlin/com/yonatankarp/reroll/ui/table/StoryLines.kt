package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * What was told since the last answer, in order: each scene as it read, the first with its first letter large in the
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

/** A scene's text with its first letter large, the drop cap. */
@Composable
private fun Opening(text: String) {
    val cap = MaterialTheme.typography.displaySmall
    val words = buildAnnotatedString {
        withStyle(SpanStyle(fontFamily = cap.fontFamily, fontSize = cap.fontSize, color = cap.color)) { append(text.take(1)) }
        append(text.drop(1))
    }
    Text(words, style = MaterialTheme.typography.bodyLarge)
}
