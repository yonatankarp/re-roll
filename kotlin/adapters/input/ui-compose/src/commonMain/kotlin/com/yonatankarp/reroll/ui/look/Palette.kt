package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color

/**
 * The colours of a Player's Handbook page: parchment and ink, deep red headings, gold rules, and the leather of the bar
 * across the top. Every colour on screen is one of these.
 */
object Palette {
    /** The page. */
    val parchment = Color(0xFFEEE5CE)

    /** A lighter sheet laid on the page: a card, a drawer, a button. */
    val panel = Color(0xFFFBF6E9)

    /** Text. */
    val ink = Color(0xFF221B12)

    /** Text that matters less: a hint, a credit. */
    val muted = Color(0xFF5E5240)

    /** The rules under headings and along the bar's lower edge. */
    val gold = Color(0xFFC9AD6A)

    /** The border of something to press or to read as a card. */
    val edge = Color(0xFF86693A)

    /** Headings, and the button to press when there is one to prefer. */
    val accent = Color(0xFF58180D)

    /** The ring the preferred button wears while it has the keyboard's focus: it stands out on its red and the page alike. */
    val brass = Color(0xFF9C7A2E)

    /** Text on [accent]. */
    val accentInk = Color(0xFFFBF6E9)

    /** A [panel] while it is pressed: the parchment darkens. */
    val pressed = Color(0xFFF2E2BF)

    /** An [accent] while it is pressed. */
    val accentPressed = Color(0xFF3F1009)

    /** The bar across the top. */
    val leather = Color(0xFF2B1D14)

    /** Text on [leather]. */
    val leatherInk = Color(0xFFEEE5CE)

    /** [leather] while a button on it is pressed. */
    val leatherPressed = Color(0xFF45301F)

    /** The light falling on the page, from its upper left. */
    val glow = Color(0xB3FFFAEB)

    /** The age gathering in the page's lower right. */
    val age = Color(0x38C9AD6A)

    /** A sheen in the middle of the page, a little above and right of its centre. */
    val sheen = Color(0x40FFFFFF)
}
