package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.unit.dp

/**
 * The book's sizes: the space between things, each a step of the rhythm 8, 16, 24 and 40 ([rhythm]), the widths of its columns and drawer, the heights of its cards and
 * paintings, the room a page keeps to be read in, the lines it draws and how far a sheet stands off the page.
 */
object Sizes {
    /** Between a bar's buttons, and between the lines of a short text. */
    val near = 8.dp

    /** Between the parts of a drawer. */
    val apart = 16.dp

    /** A page's margin, and the space between cards. */
    val margin = 16.dp

    /** Below the last line of a sheet from below, clear of a phone's edge. */
    val sheetFoot = 24.dp

    /** The least a control measures either way: a fingertip. */
    val fingertip = 48.dp

    /** The border of a card, a drawer or a button, and a hairline. */
    val line = 1.dp

    /** The gold rule under a section's heading. */
    val rule = 2.dp

    /** The ring a control with the keyboard's focus wears. */
    val ring = 2.dp

    /** The gap between a control and the ring it wears with the keyboard's focus. */
    val ringGap = 2.dp

    /** A secondary button's border. */
    val control = 1.5.dp

    /** Between a heading and a long thing under it, between groups of choices. */
    val wide = 24.dp

    /** A desktop page's margin inside the book, and the most of a shelf's spacing. */
    val pagePad = 40.dp

    /** A phone page's margin. */
    val phoneMargin = 16.dp

    /** How tall the leather bar is on a desktop or a tablet. */
    val bar = 60.dp

    /** How tall the leather bar is on a phone. */
    val phoneBar = 52.dp

    /** How tall the phone's leather bar at its foot is, above the system's own inset. */
    val bottomBar = 56.dp

    /** The gold rule over the phone's bottom bar's item that is open. */
    val tabRule = 2.dp

    /** Where the bar's stitches run, above its gilt hairline, and the tooled line inside the book's cover. */
    val tooling = 5.dp

    /** A stitch along the bar, and the gap after it. */
    val stitch = 5.dp
    val stitchGap = 4.dp

    /** The book on the table: in from the window's sides, below the bar and above the window's foot. */
    val bookSide = 32.dp
    val bookTop = 16.dp
    val bookFoot = 18.dp

    /** The book's leather cover around its pages. */
    val cover = 12.dp

    /** The gilt along a page's fore-edge, and the gilt of the page stack at its foot. */
    val giltEdge = 2.dp
    val pageStack = 3.dp

    /** The page curving into the spine: its fold, then the shade that fades from it. */
    val gutterFold = 10.dp
    val gutterShade = 56.dp

    /** A plate's gilt moulding around its painting. */
    val moulding = 9.dp

    /** A seal beside a choice. */
    val seal = 32.dp

    /** A seal on a tile's corner, and how far it stands out past the corner. */
    val tileSeal = 24.dp
    val sealOut = 8.dp

    /** The least height of a tile. */
    val tile = 64.dp

    /** A keycap, and the key drawn on it. */
    val keycap = 24.dp
    val keyGlyph = 16.dp

    /** The widest a letter stands over the book, and its margin. */
    val letter = 520.dp
    val letterPad = 24.dp

    /** A medallion in a companion's seat under the plate, and in the bar beside the hero's figures. */
    val medallion = 40.dp
    val smallMedallion = 32.dp

    /** The medallion in the player's own seat, larger than a companion's. */
    val ownMedallion = 56.dp

    /** The least a seat's bar of hit points spans, on a desktop's page and on one page; and how thick it is. */
    val seatBar = 88.dp
    val compactSeatBar = 64.dp
    val seatBarHeight = 6.dp

    /** The ornament at the middle of a divider. */
    val fleuronWidth = 48.dp
    val fleuronHeight = 24.dp

    /** The least height of a choice. */
    val choice = 56.dp

    /** The least width of a primary or secondary button. */
    val button = 120.dp

    /** An icon inline with a button's label or a line of text. */
    val icon = 20.dp

    /** A picture on a tile, at its drawing's own grid so its lines fall crisp. */
    val tilePicture = 24.dp

    /** How far a slip of vellum, something the player can pick, lifts off the page. */
    val lift = 3.dp

    /** How far a folio or a letter floats over the book. */
    val float = 24.dp

    /** How wide a drawer is beside the page. */
    val drawer = 360.dp

    /** A cover's width on a phone, where a card is a row. */
    val thumbWidth = 96.dp

    /** The height of the cover across the top of the setup screen. */
    val banner = 180.dp

    /**
     * The least room one page keeps below its painting where its choices scroll anyway, to see its title, read a few
     * lines and see a choice or two; where every choice can be shown, the page keeps what they need instead.
     */
    val readingRoom = 400.dp

    /** The least of the painting across the top of one page worth showing; with less room it is left out. */
    val leastBanner = 96.dp

    /** Between a scene's drop cap and the lines beside it. */
    val capGap = 8.dp

    /** The width of the number before a choice. */
    val number = 28.dp

    /** The least width of a stepper's value, so its buttons line up from row to row. */
    val stepperValue = 96.dp

    /** How far a card stands off the page. */
    val cardLift = 2.dp

    /** The rule tying a pick's details to the tile above them. */
    val tie = 4.dp

    /** A hero's medallion beside its name while it is made, on a desktop's page and folded on one page. */
    val heroMedallion = 96.dp
    val foldedMedallion = 56.dp

    /** A stepper's value, between its signs. */
    val stepperNumber = 56.dp

    /** A coin beside money: a treasure card's title, a shop's purse. */
    val coin = 24.dp

    /** The rule along the top of a moment to celebrate, such as a level reached. */
    val fanfareRule = 4.dp

    /** The widest a column of a book's table grows before its words wrap. */
    val tableColumn = 240.dp

    /** How far a moment drawn above the choices, such as treasure found, rises as it comes in. */
    val rise = 10.dp

    /** Every space between things, each a step of the book's rhythm. */
    internal val spaces = listOf(near, apart, margin, sheetFoot, wide, pagePad, phoneMargin, letterPad, capGap)

    /** The book's rhythm: the only steps space between things is measured in. */
    internal val rhythm = listOf(8.dp, 16.dp, 24.dp, 40.dp)
}
