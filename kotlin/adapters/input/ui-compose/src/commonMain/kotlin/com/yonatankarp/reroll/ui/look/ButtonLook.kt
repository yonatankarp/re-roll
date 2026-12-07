package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color

/** How a [BookButton] looks: its colours at rest and pressed, its text, its border. */
enum class ButtonLook(val rest: Color, val pressed: Color, val text: Color, val border: Color) {
    /** The button to prefer, such as the safe choice in a confirmation. */
    Filled(Palette.accent, Palette.accentPressed, Palette.accentInk, Palette.accent),

    /** Any other button on the page. */
    Plain(Palette.panel, Palette.pressed, Palette.ink, Palette.edge),

    /** A button on the leather bar. */
    Leather(Palette.leather, Palette.leatherPressed, Palette.leatherInk, Palette.gold),
}
