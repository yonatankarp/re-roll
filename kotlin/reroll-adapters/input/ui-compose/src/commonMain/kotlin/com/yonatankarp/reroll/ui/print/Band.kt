package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/**
 * The band under a printout's head: its abilities down a narrow column, its boxes three to a line beside them with its
 * tallies and the blocks beside them under, and the blocks aside in a column of their own.
 */
@Composable
internal fun Band(printout: Printout, look: Printed) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Printed.GUTTER)) {
        if (printout.abilities.isNotEmpty()) {
            Column(Modifier.width(Printed.ABILITY_COLUMN), verticalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
                printout.abilities.forEach { AbilityBox(it, look) }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Printed.GUTTER)) {
            if (printout.boxes.isNotEmpty()) BoxGrid(printout.boxes, BOXES_IN_A_LINE, look)
            printout.tallies.forEach { TallyBox(it, look) }
            printout.beside.forEach { WholeBlock(it, look) }
        }
        if (printout.aside.isNotEmpty()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Printed.GUTTER)) {
                printout.aside.forEach { WholeBlock(it, look) }
            }
        }
    }
}

/** The boxes in a line of the band. */
private const val BOXES_IN_A_LINE = 3
