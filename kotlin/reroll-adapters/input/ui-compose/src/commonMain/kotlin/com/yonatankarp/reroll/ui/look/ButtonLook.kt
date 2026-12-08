package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * How a [BookButton] looks: its colours at rest and pressed, its text, its border, and its ring, the border it wears
 * while it has the keyboard's focus, which stands out at 3:1 from the button and, it or the button, from the ground it
 * stands on; each in the scheme the page is drawn in.
 */
enum class ButtonLook {
    /** The button to prefer, such as the safe choice in a confirmation. */
    Filled,

    /** Any other button on the page. */
    Plain,

    /** A button on the leather bar. */
    Leather,
    ;

    /** This look's colour at rest in [scheme]. */
    fun rest(scheme: Scheme): Color = when (this) {
        Filled -> scheme.accent
        Plain -> scheme.panel
        Leather -> scheme.leather
    }

    /** This look's colour while pressed in [scheme]. */
    fun pressed(scheme: Scheme): Color = when (this) {
        Filled -> scheme.accentPressed
        Plain -> scheme.pressed
        Leather -> scheme.leatherPressed
    }

    /** This look's text in [scheme]. */
    fun text(scheme: Scheme): Color = when (this) {
        Filled -> scheme.accentInk
        Plain -> scheme.ink
        Leather -> scheme.leatherInk
    }

    /** This look's border at rest in [scheme]. */
    fun border(scheme: Scheme): Color = when (this) {
        Filled -> scheme.accent
        Plain -> scheme.edge
        Leather -> scheme.leatherGold
    }

    /** This look's ring, with the keyboard's focus, in [scheme]. */
    fun ring(scheme: Scheme): Color = when (this) {
        Filled -> scheme.brass
        Plain -> scheme.accent
        Leather -> scheme.leatherInk
    }

    /** This look's colour at rest where it is drawn. */
    val rest: Color @Composable @ReadOnlyComposable get() = rest(Palette)

    /** This look's colour while pressed where it is drawn. */
    val pressed: Color @Composable @ReadOnlyComposable get() = pressed(Palette)

    /** This look's text where it is drawn. */
    val text: Color @Composable @ReadOnlyComposable get() = text(Palette)

    /** This look's border at rest where it is drawn. */
    val border: Color @Composable @ReadOnlyComposable get() = border(Palette)

    /** This look's ring where it is drawn. */
    val ring: Color @Composable @ReadOnlyComposable get() = ring(Palette)
}
