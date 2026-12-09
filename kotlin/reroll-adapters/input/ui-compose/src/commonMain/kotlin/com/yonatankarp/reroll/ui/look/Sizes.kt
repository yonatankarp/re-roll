package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The book's sizes: the space between things, the widths of its columns and drawer, the heights of its cards and
 * paintings, the room a page keeps to be read in, the lines it draws and how far a sheet stands off the page.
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

    /** A cover's width on a card side by side, a book standing on the shelf. */
    val coverWidth = 120.dp

    /** A cover's height on a card side by side. */
    val coverHeight = 180.dp

    /** A cover's width on a phone, where a card is a row. */
    val thumbWidth = 80.dp

    /** A cover's height on a phone. */
    val thumbHeight = 120.dp

    /** The width of the scene's painting on a save's card. */
    val sceneWidth = 112.dp

    /** The height of the scene's painting on a save's card. */
    val sceneHeight = 72.dp

    /** The height of the cover across the top of the setup screen. */
    val banner = 180.dp

    /** The height of the scene's painting across the top of a tablet's one page. */
    val tabletBanner = 260.dp

    /**
     * The room one page keeps below its painting in a short window, to read a few lines and see the first choice whole,
     * growing with the text.
     */
    val readingRoom = 320.sp

    /** The least of the painting across the top of one page worth showing; with less room it is left out. */
    val leastBanner = 96.dp

    /** Between a scene's drop cap and the lines beside it. */
    val capGap = 4.dp

    /** The width of the number before a choice. */
    val number = 28.dp

    /** The least width of a stepper's value, so its buttons line up from row to row. */
    val stepperValue = 96.dp

    /** How far a card stands off the page. */
    val cardLift = 2.dp

    /** How far a drawer stands off the page. */
    val drawerLift = 8.dp

    /** A coin beside money: a treasure card's title, a shop's purse. */
    val coin = 24.dp

    /** How far a moment drawn above the choices, such as treasure found, rises as it comes in. */
    val rise = 10.dp
}
