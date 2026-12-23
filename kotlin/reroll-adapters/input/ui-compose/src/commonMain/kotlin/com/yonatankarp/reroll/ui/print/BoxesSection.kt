package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed

/**
 * A printed section of boxes or shields under its heading: its rows as boxes, six to a line, each a sixth of the line
 * however few the section has, its label in capitals, its value large and its note under it; a shield's note, as
 * an ability's score, in a small box of its own.
 */
@Composable
internal fun BoxesSection(section: Sheet.Section, look: Printed) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
        SectionHeading(section.title, look)
        section.rows.chunked(IN_A_LINE).forEach { line ->
            // Each box as tall as the line's tallest.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
                line.forEach { PrintedBox(it, section.layout == Sheet.Section.Layout.Shields, look, Modifier.weight(1f).fillMaxHeight()) }
                // A short line keeps its boxes as wide as a full line's.
                repeat(IN_A_LINE - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A printed box: [row]'s label, its value large, and its note, set in a small box of its own where it is [scored]. */
@Composable
private fun PrintedBox(row: Sheet.Row, scored: Boolean, look: Printed, modifier: Modifier) {
    val corner = RoundedCornerShape(Printed.CORNER)
    Column(
        modifier.border(Printed.BOX_RULE, Printed.INK, corner).padding(Printed.NEAR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Printed.NEAR / 3),
    ) {
        Text(row.label, style = look.label, textAlign = TextAlign.Center)
        Text(row.value, style = look.figure, textAlign = TextAlign.Center)
        row.note?.let { note ->
            val ringed = if (scored) Modifier.border(Printed.HAIRLINE * 2, Printed.INK, corner).padding(horizontal = Printed.NEAR, vertical = Printed.HAIRLINE * 2) else Modifier
            Text(note, ringed, style = look.small, textAlign = TextAlign.Center)
        }
    }
}

/** The most boxes to a line. */
private const val IN_A_LINE = 6
