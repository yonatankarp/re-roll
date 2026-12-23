package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed

/**
 * A printed row of a section laid out as [layout], on a hairline: a mark's dot, filled where [row] is marked, then its
 * value and label and its note at the end of the line; a list's label, its note under it, and its value at the end of
 * the line.
 */
@Composable
internal fun SectionRow(row: Sheet.Row, layout: Sheet.Section.Layout, look: Printed) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = Printed.NEAR / 3),
            horizontalArrangement = Arrangement.spacedBy(Printed.NEAR),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (layout) {
                Sheet.Section.Layout.Marks -> {
                    Dot(row.marked)
                    Text(row.value, Modifier.widthIn(min = Printed.GUTTER), style = look.number, textAlign = TextAlign.End)
                    Text(row.label, Modifier.weight(1f), style = look.text)
                    row.note?.let { Text(it, style = look.small) }
                }
                Sheet.Section.Layout.List, Sheet.Section.Layout.Boxes, Sheet.Section.Layout.Shields -> {
                    Column(Modifier.weight(1f)) {
                        Text(row.label, style = look.text)
                        row.note?.let { Text(it, style = look.small) }
                    }
                    if (row.value.isNotEmpty()) Text(row.value, style = look.text, textAlign = TextAlign.End)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(Printed.HAIRLINE).background(Printed.INK))
    }
}

/** A mark's dot: a ring, filled where it is [marked]. */
@Composable
private fun Dot(marked: Boolean) {
    Canvas(Modifier.size(Printed.DOT)) {
        val weight = Printed.HAIRLINE.toPx() * 2
        if (marked) {
            drawCircle(Printed.INK)
        } else {
            drawCircle(Printed.INK, radius = size.minDimension / 2 - weight / 2, style = Stroke(weight))
        }
    }
}
