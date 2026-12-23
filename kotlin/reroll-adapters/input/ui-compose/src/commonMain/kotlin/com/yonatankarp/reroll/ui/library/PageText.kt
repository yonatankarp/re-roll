package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/** A section's [page] set in the book's face: its headings, its paragraphs with their emphasis, its lists and its tables. */
@Composable
internal fun PageText(page: List<PageBlock>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Sizes.apart)) {
        page.forEach { block ->
            when (block) {
                is PageBlock.Heading -> Text(block.text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall, color = Palette.label)
                is PageBlock.Paragraph -> Text(runsText(block.runs), style = MaterialTheme.typography.bodyLarge)
                is PageBlock.Table -> PageTable(block)
                is PageBlock.Item -> Row(horizontalArrangement = Arrangement.spacedBy(Sizes.near)) {
                    Text(BULLET, Modifier.padding(start = Sizes.near), style = MaterialTheme.typography.bodyLarge)
                    Text(runsText(block.runs), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** The runs as one string, each in its weight and slant. */
internal fun runsText(runs: List<PageBlock.Run>): AnnotatedString = buildAnnotatedString {
    runs.forEach { run ->
        val style = SpanStyle(fontWeight = if (run.bold) FontWeight.Bold else null, fontStyle = if (run.italic) FontStyle.Italic else null)
        withStyle(style) { append(run.text) }
    }
}

private const val BULLET = "•"
