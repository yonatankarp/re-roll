package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color

/**
 * How a [BookButton] looks: its colours at rest and pressed, its text, its border, and its [ring], the border it wears
 * while it has the keyboard's focus, dark or light against the ground the button stands on.
 */
enum class ButtonLook(val rest: Color, val pressed: Color, val text: Color, val border: Color, val ring: Color) {
    /** The button to prefer, such as the safe choice in a confirmation. */
    Filled(Palette.accent, Palette.accentPressed, Palette.accentInk, Palette.accent, Palette.ink),

    /** Any other button on the page. */
    Plain(Palette.panel, Palette.pressed, Palette.ink, Palette.edge, Palette.accent),

    /** A button on the leather bar. */
    Leather(Palette.leather, Palette.leatherPressed, Palette.leatherInk, Palette.gold, Palette.leatherInk),
}
