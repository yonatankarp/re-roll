package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * A sheet as it is printed: black ink on white paper, whatever scheme the book is drawn in, in the book's [faces] at a
 * printed page's sizes, a point to a dp: the hero's [name]; the line under it ([subtitle]); the words beside it
 * ([tags]); a section's [heading]; a box's or a column's [label], in capitals; a box's [figure]; a row's [text]; and the
 * [small] print, a box's note and the page's foot.
 */
class Printed(faces: Faces) {
    val name = TextStyle(fontFamily = faces.title, fontSize = 30.sp, lineHeight = 32.sp, letterSpacing = 0.01.em, color = INK)
    val subtitle = TextStyle(fontFamily = faces.body, fontStyle = FontStyle.Italic, fontSize = 12.sp, lineHeight = 15.sp, color = INK)
    val tags = TextStyle(fontFamily = faces.face, fontSize = 9.sp, lineHeight = 12.sp, color = INK)
    val heading = TextStyle(fontFamily = faces.heading, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.02.em, color = INK)
    val label = TextStyle(fontFamily = faces.caps, fontWeight = FontWeight.Bold, fontSize = 7.sp, lineHeight = 9.sp, letterSpacing = 0.06.em, color = INK)
    val figure = TextStyle(fontFamily = faces.title, fontSize = 20.sp, lineHeight = 22.sp, color = INK)
    val text = TextStyle(fontFamily = faces.body, fontSize = 10.sp, lineHeight = 13.sp, color = INK)
    val number = TextStyle(fontFamily = faces.caps, fontWeight = FontWeight.Bold, fontSize = 9.sp, lineHeight = 13.sp, color = INK)
    val small = TextStyle(fontFamily = faces.face, fontSize = 8.sp, lineHeight = 10.sp, color = INK)

    companion object {
        /** The paper: white, so a printer lays down no ink but the sheet's. */
        val PAPER = Color.White

        /** The ink: black, so the page prints the same in colour or black and white. */
        val INK = Color.Black

        /** An A4 page, a point to a dp, the paper sold the world over but in North America, whose Letter is as wide and shorter. */
        val PAGE_WIDTH = 595.dp
        val PAGE_HEIGHT = 842.dp

        /** The page's margin, half an inch, inside what every printer can reach. */
        val MARGIN = 36.dp

        /** Between the page's columns, and between its parts. */
        val GUTTER = 18.dp

        /** Between a section's parts, a box's lines and a row's columns. */
        val NEAR = 6.dp

        /** A box's corners and a rule's weight: the box's and a heading's rule, and a row's hairline. */
        val CORNER = 6.dp
        val BOX_RULE = 1.5.dp
        val HAIRLINE = 0.5.dp

        /** A mark's dot, and a ring to fill in by hand. */
        val DOT = 7.dp

        /** The printed column of abilities. */
        val ABILITY_COLUMN = 80.dp

        /** The room a box keeps for its figure where it has none, to be written in by hand. */
        val FIGURE = 22.dp
    }
}
