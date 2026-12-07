package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.unit.dp

/**
 * The book's sizes: the space between things, the widths of its columns and drawer, the heights of its cards, the
 * lines it draws and how far a sheet stands off the page.
 */
object Sizes {
    /** Between a bar's buttons, and between the lines of a short text. */
    val near = 8.dp

    /** Between the parts of a drawer. */
    val apart = 12.dp

    /** A page's margin, and the space between cards. */
    val margin = 16.dp

    /** Below the last line of a sheet from below, clear of a phone's edge. */
    val sheetFoot = 24.dp

    /** The least a control measures either way: a fingertip. */
    val fingertip = 48.dp

    /** The border of a card, a drawer or a button. */
    val line = 1.dp

    /** The gold rule under a section's heading. */
    val rule = 2.dp

    /** The ring a control with the keyboard's focus wears, and the gold rule along the bar's lower edge. */
    val ring = 3.dp

    /** The widest the page's column grows, centred in a wider window. */
    val page = 1080.dp

    /** The reading column the menu shares with the story. */
    val column = 760.dp

    /** How wide a drawer is beside the page. */
    val drawer = 360.dp

    /** A card's height on a phone, where it is a row. */
    val row = 72.dp

    /** A card's height side by side. */
    val card = 160.dp

    /** How far a card stands off the page. */
    val cardLift = 2.dp

    /** How far a drawer stands off the page. */
    val drawerLift = 8.dp
}
