package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color

/**
 * The colours of a Player's Handbook page: parchment and ink, deep red headings, gold rules, and the leather of the bar
 * across the top, as the page is read by day ([Light]) or with the system's dark scheme ([Dark]). Every colour on
 * screen is one of these, read through [Palette].
 */
class Scheme(
    /** The page. */
    val parchment: Color,

    /** A lighter sheet laid on the page: a card, a drawer, a button. */
    val panel: Color,

    /** Text. */
    val ink: Color,

    /** Text that matters less: a hint, a credit. */
    val muted: Color,

    /** The rules under headings and between the pages. */
    val gold: Color,

    /** The border of something to press or to read as a card. */
    val edge: Color,

    /** Headings, and the button to press when there is one to prefer. */
    val accent: Color,

    /** The ring the preferred button wears while it has the keyboard's focus: it stands out on its red and the page alike; in the dark, where the button is a light gold, a dark band inside it. */
    val brass: Color,

    /** Text on [accent]. */
    val accentInk: Color,

    /** A [panel] while it is pressed: the parchment darkens. */
    val pressed: Color,

    /** An [accent] while it is pressed. */
    val accentPressed: Color,

    /** The bar across the top. */
    val leather: Color,

    /** Text on [leather]. */
    val leatherInk: Color,

    /** [leather] while a button on it is pressed. */
    val leatherPressed: Color,

    /** The rule along the bar's lower edge and the border of a button on it, gold on the leather in either scheme. */
    val leatherGold: Color,

    /** The light falling on the page, from its upper left. */
    val glow: Color,

    /** The age gathering in the page's lower right. */
    val age: Color,

    /** A sheen in the middle of the page, a little above and right of its centre. */
    val sheen: Color,
) {
    companion object {
        /** The page by day: parchment and ink. */
        val Light = Scheme(
            parchment = Color(0xFFEEE5CE),
            panel = Color(0xFFFBF6E9),
            ink = Color(0xFF221B12),
            muted = Color(0xFF5E5240),
            gold = Color(0xFFC9AD6A),
            edge = Color(0xFF86693A),
            accent = Color(0xFF58180D),
            brass = Color(0xFF9C7A2E),
            accentInk = Color(0xFFFBF6E9),
            pressed = Color(0xFFF2E2BF),
            accentPressed = Color(0xFF3F1009),
            leather = Color(0xFF2B1D14),
            leatherInk = Color(0xFFEEE5CE),
            leatherPressed = Color(0xFF45301F),
            leatherGold = Color(0xFFC9AD6A),
            glow = Color(0xB3FFFAEB),
            age = Color(0x38C9AD6A),
            sheen = Color(0x40FFFFFF),
        )

        /** The page in the dark: ink-dark paper, light ink, gold headings, the leather darker still. */
        val Dark = Scheme(
            parchment = Color(0xFF17130F),
            panel = Color(0xFF241D16),
            ink = Color(0xFFEDE3CC),
            muted = Color(0xFFB3A688),
            gold = Color(0xFF5A4630),
            edge = Color(0xFF9A7D4C),
            accent = Color(0xFFE0B062),
            brass = Color(0xFF17130F),
            accentInk = Color(0xFF1A1408),
            pressed = Color(0xFF3A2C1C),
            accentPressed = Color(0xFFC8963F),
            leather = Color(0xFF0F0C09),
            leatherInk = Color(0xFFEDE3CC),
            leatherPressed = Color(0xFF2A2017),
            leatherGold = Color(0xFFC9AD6A),
            glow = Color(0x14E0B062),
            age = Color(0x1A922610),
            sheen = Color(0x00FFFFFF),
        )
    }
}
