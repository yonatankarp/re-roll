package com.yonatankarp.reroll.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.yonatankarp.reroll.ui.look.Palette
import com.yonatankarp.reroll.ui.look.Sizes

/**
 * A book's [table] as the handbook sets one: its header in bold over a rule, every other row on a pressed band, its
 * columns lined up. Its columns share the room there is, each as wide as its words up to [Sizes.tableColumn], and
 * narrow to their longest word when the room is short; a table wider still, on a phone, scrolls sideways.
 */
@Composable
internal fun PageTable(table: PageBlock.Table, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val room = maxWidth
        Layout(
            content = {
                table.header.forEach { Cell(it, bold = true, banded = false) }
                table.rows.forEachIndexed { row, cells -> cells.forEach { Cell(it, bold = false, banded = row % 2 == 0) } }
            },
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) { cells, _ ->
            val columns = table.header.size
            val rows = cells.chunked(columns)
            val widest = (0 until columns).map { column -> rows.maxOf { it[column].maxIntrinsicWidth(Constraints.Infinity) }.coerceAtMost(Sizes.tableColumn.roundToPx()) }
            val least = (0 until columns).map { column -> minOf(widest[column], rows.maxOf { it[column].minIntrinsicWidth(Constraints.Infinity) }) }
            val widths = shared(widest, least, room.roundOrInfinite { it.roundToPx() })
            val heights = rows.map { row -> row.withIndex().maxOf { (column, cell) -> cell.minIntrinsicHeight(widths[column]) } }
            val placeables = rows.mapIndexed { r, row -> row.mapIndexed { column, cell -> cell.measure(Constraints.fixed(widths[column], heights[r])) } }
            layout(widths.sum(), heights.sum()) {
                var y = 0
                placeables.forEachIndexed { r, row ->
                    var x = 0
                    row.forEachIndexed { column, placeable ->
                        placeable.place(x, y)
                        x += widths[column]
                    }
                    y += heights[r]
                }
            }
        }
    }
}

// The widths of columns that would be [widest] and can be no narrower than [least], in [room]: each as wide as it
// would be where they fit, else each given its least and a share of what room is left as it would grow by.
private fun shared(widest: List<Int>, least: List<Int>, room: Int): List<Int> {
    val want = widest.sum()
    val need = least.sum()
    if (want <= room || want == need) return widest
    if (need >= room) return least
    val share = (room - need).toFloat() / (want - need)
    return widest.indices.map { least[it] + ((widest[it] - least[it]) * share).toInt() }
}

private fun Dp.roundOrInfinite(toPx: (Dp) -> Int): Int = if (this == Dp.Infinity) Int.MAX_VALUE else toPx(this)

// A cell: a header's in bold over its part of the rule, a row's on the band every other row.
@Composable
private fun Cell(cell: PageBlock.Cell, bold: Boolean, banded: Boolean) {
    val rule = Palette.label
    val look = when {
        bold -> Modifier.drawBehind { drawLine(rule, Offset(0f, size.height), Offset(size.width, size.height), Sizes.line.toPx()) }
        banded -> Modifier.background(Palette.band)
        else -> Modifier
    }
    Text(
        runsText(cell.runs),
        look.padding(horizontal = Sizes.near, vertical = Sizes.capGap),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (bold) FontWeight.Bold else null),
    )
}
