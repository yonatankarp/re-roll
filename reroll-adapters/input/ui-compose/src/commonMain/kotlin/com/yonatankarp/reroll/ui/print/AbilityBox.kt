package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Printed

/** An ability in the printed column of them: [row]'s name in capitals, its modifier large, its score ringed under it. */
@Composable
internal fun AbilityBox(row: Sheet.Row, look: Printed) {
    val corner = RoundedCornerShape(Printed.CORNER)
    Column(
        Modifier.fillMaxWidth().border(Printed.BOX_RULE, Printed.INK, corner).padding(Printed.NEAR),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Printed.NEAR / 3),
    ) {
        PrintedText(row.label, look.label, textAlign = TextAlign.Center)
        PrintedText(row.value, look.figure, textAlign = TextAlign.Center)
        row.note?.let { score ->
            PrintedText(
                score, look.text,
                Modifier.border(Printed.HAIRLINE * 2, Printed.INK, corner).padding(horizontal = Printed.NEAR, vertical = Printed.HAIRLINE * 2),
                TextAlign.Center,
            )
        }
    }
}
