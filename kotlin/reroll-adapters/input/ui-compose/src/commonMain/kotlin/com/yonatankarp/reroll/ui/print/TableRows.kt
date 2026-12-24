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
import androidx.compose.ui.Modifier
import com.yonatankarp.reroll.ui.look.Printed

/** A printed table's heads: each column's head in capitals, over a rule. */
@Composable
internal fun TableHeads(columns: List<Block.Table.Column>, look: Printed) {
    TableLine(columns, columns.map { it.head }) { cell, modifier -> PrintedText(cell, look.label, modifier) }
}

/** A printed table's line of [cells], each in its column's share of the width, on a hairline. */
@Composable
internal fun TableCells(columns: List<Block.Table.Column>, cells: List<String>, look: Printed) {
    TableLine(columns, cells) { cell, modifier -> PrintedText(cell, look.text, modifier) }
}

@Composable
private fun TableLine(columns: List<Block.Table.Column>, cells: List<String>, cell: @Composable (String, Modifier) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = Printed.NEAR / 3), horizontalArrangement = Arrangement.spacedBy(Printed.NEAR)) {
            columns.zip(cells).forEach { (column, words) -> cell(words, Modifier.weight(column.share)) }
        }
        Box(Modifier.fillMaxWidth().height(Printed.HAIRLINE).background(Printed.INK))
    }
}
