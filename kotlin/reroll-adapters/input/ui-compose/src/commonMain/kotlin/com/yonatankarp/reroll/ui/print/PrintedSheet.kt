package com.yonatankarp.reroll.ui.print

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.look.Faces
import com.yonatankarp.reroll.ui.look.Printed
import com.yonatankarp.reroll.ui.print.Placed.Column
import com.yonatankarp.reroll.ui.print.Placed.Piece

/**
 * The [page]th of [sheet]'s printed pages, the first being 0: an A4 page of black ink on white paper, a point to a dp.
 * The sheet's head, its title, the line under it and its words, stands across the first page; then each of its
 * sections that has rows, in the system's order: boxes and shields across the page, each box its label, its figure
 * and its note; marks and lists flowing down two columns and on to the next page, a mark a dot filled where it is
 * marked, then its value and label, and a list's row its label with its value at the end of the line. A row's answers,
 * pictures and folded details stay in the game. Each page's foot names [adventure] and the game, and which page of how
 * many it is, which is also sent up ([onPages]) as the pages are laid out.
 */
@Composable
fun PrintedSheet(sheet: Sheet, adventure: String, page: Int, onPages: (Int) -> Unit = {}) {
    val look = Printed(Faces.read())
    val sections = remember(sheet) { sheet.sections.filter { it.rows.isNotEmpty() } }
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
        val footRoom = measured("room", full) { Foot(adventure, 1, 1, look) }.height
        val head = measured("head", full) { Head(sheet, look) }
        val pieces = sections.mapIndexed { index, section ->
            if (section.layout.across) {
                Pieces.Across(measured("across-$index", full) { BoxesSection(section, look) })
            } else {
                Pieces.Run(
                    measured("heading-$index", narrow) { SectionHeading(section.title, look) },
                    measured("continued-$index", narrow) { SectionHeading("${section.title}, continued", look) },
                    section.rows.mapIndexed { row, it -> measured("row-$index-$row", narrow) { SectionRow(it, section.layout, look) } },
                )
            }
        }
        val parts = listOf(Part.Across(head.height)) + pieces.map { it.part }
        val placed = flow(parts, constraints.maxHeight - 2 * margin - footRoom - gutter, gutter)
        val pages = (placed.maxOfOrNull { it.page } ?: 0) + 1
        onPages(pages)
        val foot = measured("foot", full) { Foot(adventure, page + 1, pages, look) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placed.filter { it.page == page }.forEach { at ->
                val x = margin + if (at.column == Column.Right) half + gutter else 0
                val y = margin + at.top
                val piece = at.piece
                when (piece) {
                    is Piece.Whole -> if (piece.part == 0) head else pieces[piece.part - 1].whole
                    is Piece.Heading -> pieces[piece.part - 1].heading(piece.continued)
                    is Piece.Row -> pieces[piece.part - 1].row(piece.row)
                }?.place(x, y)
            }
            foot.place(margin, constraints.maxHeight - margin - foot.height)
        }
    }
}

/** Whether a section of this layout stands across the page: boxes and shields do, marks and lists flow in columns. */
private val Sheet.Section.Layout.across: Boolean
    get() = when (this) {
        Sheet.Section.Layout.Boxes, Sheet.Section.Layout.Shields -> true
        Sheet.Section.Layout.List, Sheet.Section.Layout.Marks -> false
    }

/** A section measured for the page: across it whole, or in a column as its heading, the heading of its rest and its rows. */
private sealed interface Pieces {
    val part: Part
    val whole: Placeable?
    fun heading(continued: Boolean): Placeable?
    fun row(row: Int): Placeable?

    class Across(override val whole: Placeable) : Pieces {
        override val part = Part.Across(whole.height)
        override fun heading(continued: Boolean): Placeable? = null
        override fun row(row: Int): Placeable? = null
    }

    class Run(private val first: Placeable, private val rest: Placeable, private val rows: List<Placeable>) : Pieces {
        override val part = Part.Run(maxOf(first.height, rest.height), rows.map { it.height })
        override val whole: Placeable? = null
        override fun heading(continued: Boolean): Placeable = if (continued) rest else first
        override fun row(row: Int): Placeable = rows[row]
    }
}
