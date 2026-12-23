package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import com.yonatankarp.reroll.ui.look.Faces
import com.yonatankarp.reroll.ui.look.Printed
import com.yonatankarp.reroll.ui.print.Placed.Column
import com.yonatankarp.reroll.ui.print.Placed.Piece

/**
 * The [page]th of [printout]'s printed pages, the first being 0: an A4 page of black ink on white paper, a point to a
 * dp. The head and the band under it stand across the first page; then the rest of the printout flows down two
 * columns and on to the next page, a section or a table broken only between two of its rows, its heading said again
 * over the rest with ", continued". Each page's foot names the [place] it was printed
 * from and the game, and which page of how many it is, which is also sent up ([onPages]) as the pages are laid out.
 * Each line of words is told to [onInk] where it lands, once the page is laid out.
 */
@Composable
fun PrintedSheet(printout: Printout, place: String, page: Int, onPages: (Int) -> Unit = {}, onInk: (Ink) -> Unit = {}) {
    val look = Printed(Faces.read())
    CompositionLocalProvider(LocalInk provides onInk) {
        SubcomposeLayout(Modifier.size(Printed.PAGE_WIDTH, Printed.PAGE_HEIGHT).background(Printed.PAPER)) { constraints ->
            val margin = Printed.MARGIN.roundToPx()
            val gutter = Printed.GUTTER.roundToPx()
            val inner = constraints.maxWidth - 2 * margin
            val half = (inner - gutter) / 2
            val full = Constraints.fixedWidth(inner)
            val narrow = Constraints.fixedWidth(half)
            fun measured(key: String, width: Constraints, content: @Composable () -> Unit): Placeable =
                subcompose(key, content).first().measure(width)
            // The foot is as tall on every page, whatever its numbers say.
            val footRoom = measured("room", full) { Foot(place, 1, 1, look) }.height
            val head = measured("head", full) { Head(printout, look) }
            val band = measured("band", full) { Band(printout, look) }
            val runs = printout.rest.mapIndexed { index, block ->
                fun heading(continued: Boolean): @Composable () -> Unit = {
                    val title = when (block) {
                        is Block.Section -> block.section.title
                        is Block.Table -> block.title
                    }
                    Column(Modifier.fillMaxWidth()) {
                        SectionHeading(if (continued) "$title, continued" else title, look)
                        if (block is Block.Table) TableHeads(block.columns, look)
                    }
                }
                val rows: List<@Composable () -> Unit> = when (block) {
                    is Block.Section -> block.section.rows.map { row -> { SectionRow(row, block.section.layout, look) } }
                    is Block.Table -> block.lines.map { cells -> { TableCells(block.columns, cells, look) } }
                }
                Run(
                    measured("heading-$index", narrow, heading(continued = false)),
                    measured("continued-$index", narrow, heading(continued = true)),
                    rows.mapIndexed { row, content -> measured("row-$index-$row", narrow, content) },
                )
            }
            val wholes = listOf(head, band)
            val parts = wholes.map { Part.Across(it.height) } + runs.map { it.part }
            val placed = flow(parts, constraints.maxHeight - 2 * margin - footRoom - gutter, gutter)
            val pages = (placed.maxOfOrNull { it.page } ?: 0) + 1
            onPages(pages)
            val foot = measured("foot", full) { Foot(place, page + 1, pages, look) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placed.filter { it.page == page }.forEach { at ->
                    val x = margin + if (at.column == Column.Right) half + gutter else 0
                    val y = margin + at.top
                    when (val piece = at.piece) {
                        is Piece.Whole -> wholes[piece.part]
                        is Piece.Heading -> runs[piece.part - wholes.size].heading(piece.continued)
                        is Piece.Row -> runs[piece.part - wholes.size].rows[piece.row]
                    }.place(x, y)
                }
                foot.place(margin, constraints.maxHeight - margin - foot.height)
            }
        }
    }
}

/** A block of the rest measured for a column: its heading, the heading of its rest, and its rows. */
private class Run(private val first: Placeable, private val rest: Placeable, val rows: List<Placeable>) {
    val part = Part.Run(maxOf(first.height, rest.height), rows.map { it.height })

    fun heading(continued: Boolean): Placeable = if (continued) rest else first
}
