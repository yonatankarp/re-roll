package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/**
 * The head of a printout's first page: the hero's name, and beside it each of its fields, its label in capitals over
 * its value on a hairline, all over a heavy rule.
 */
@Composable
internal fun Head(printout: Printout, look: Printed) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Printed.GUTTER), verticalAlignment = Alignment.Bottom) {
            PrintedText(printout.name, look.name)
            printout.fields.forEach { field ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Printed.NEAR / 3)) {
                    PrintedText(field.label, look.label)
                    PrintedText(field.value, look.text)
                    Box(Modifier.fillMaxWidth().height(Printed.HAIRLINE).background(Printed.INK))
                }
            }
        }
        Box(Modifier.padding(top = Printed.NEAR).fillMaxWidth().height(Printed.BOX_RULE).background(Printed.INK))
    }
}
