package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed

/**
 * [rows] as boxes, [inALine] to a line, each its share of the line however few the last line has and as tall as the
 * line's tallest: its label in capitals, its value large, or room to write one where it has none, and its note under it.
 */
@Composable
internal fun BoxGrid(rows: List<Sheet.Row>, inALine: Int, look: Printed) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
        rows.chunked(inALine).forEach { line ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
                line.forEach { row -> PrintedBox(row, look, Modifier.weight(1f).fillMaxHeight()) }
                repeat(inALine - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A printed box: [row]'s label, its value large and its note. */
@Composable
private fun PrintedBox(row: Sheet.Row, look: Printed, modifier: Modifier) {
    Column(
        modifier.border(Printed.BOX_RULE, Printed.INK, RoundedCornerShape(Printed.CORNER)).padding(Printed.NEAR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Printed.NEAR / 3),
    ) {
        PrintedText(row.label, look.label, textAlign = TextAlign.Center)
        if (row.value.isEmpty()) Spacer(Modifier.height(Printed.FIGURE)) else PrintedText(row.value, look.figure, textAlign = TextAlign.Center)
        row.note?.let { PrintedText(it, look.small, textAlign = TextAlign.Center) }
    }
}
