package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import com.yonatankarp.reroll.ui.look.Printed

/** A wide printed box of [tally]'s rings: its label in capitals, then each count's label and its empty rings. */
@Composable
internal fun TallyBox(tally: Tally, look: Printed) {
    Row(
        Modifier.fillMaxWidth().border(Printed.BOX_RULE, Printed.INK, RoundedCornerShape(Printed.CORNER)).padding(Printed.NEAR * 2),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrintedText(tally.label, look.label)
        tally.counts.forEach { count ->
            Row(horizontalArrangement = Arrangement.spacedBy(Printed.NEAR / 3), verticalAlignment = Alignment.CenterVertically) {
                PrintedText(count.label, look.small)
                repeat(count.rings) { Ring() }
            }
        }
    }
}

/** An empty ring to fill in by hand. */
@Composable
private fun Ring() {
    Canvas(Modifier.size(Printed.DOT)) {
        val weight = Printed.HAIRLINE.toPx() * 2
        drawCircle(Printed.INK, radius = size.minDimension / 2 - weight / 2, style = Stroke(weight))
    }
}
