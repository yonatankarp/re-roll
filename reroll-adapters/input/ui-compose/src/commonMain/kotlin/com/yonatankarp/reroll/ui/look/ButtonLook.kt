package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * How a [BookButton] looks, one of the book's two: its colours at rest and pressed, or with the keyboard's focus, which
 * looks as a pointer resting on it does; its text; its border; and its ring, drawn a little outside it while it has the
 * keyboard's focus, standing out at 3:1 from the ground it stands on; each in the scheme the page is drawn in.
 */
enum class ButtonLook {
    /** The page's one next step, filled with ink, its words in the page's colour. */
    Primary,

    /** Any other button: ink words in the gold rule's outline. */
    Quiet,
    ;

    /** This look's colour at rest in [scheme]. */
    fun rest(scheme: Scheme): Color = when (this) {
        Primary -> scheme.ink
        Quiet -> Color.Transparent
    }

    /** This look's colour while pressed or focused in [scheme]. */
    fun pressed(scheme: Scheme): Color = when (this) {
        Primary -> scheme.inkPressed
        Quiet -> scheme.wash
    }

    /** This look's text in [scheme]. */
    fun text(scheme: Scheme): Color = when (this) {
        Primary -> scheme.parchment
        Quiet -> scheme.ink
    }

    /** This look's words in [scheme]: a [destructive] quiet button's in danger's red, as what it does cannot be taken back. */
    fun text(scheme: Scheme, destructive: Boolean): Color = if (destructive && this == Quiet) scheme.danger else text(scheme)

    /** This look's border in [scheme]. */
    fun border(scheme: Scheme): Color = when (this) {
        Primary -> scheme.ink
        Quiet -> scheme.edge
    }

    /** This look's ring, with the keyboard's focus, in [scheme]. */
    fun ring(scheme: Scheme): Color = scheme.focus

    /** How wide this look's border is. */
    val borderWidth: Dp
        get() = when (this) {
            Primary -> Sizes.line
            Quiet -> Sizes.control
        }

    /** The least width of a button of this look: a page's step has room for its words, another only a fingertip. */
    val least: Dp
        get() = when (this) {
            Primary -> Sizes.button
            Quiet -> Sizes.fingertip
        }

    /** How far a button of this look keeps its words in from its sides. */
    val inset: Dp
        get() = when (this) {
            Primary -> Sizes.wide
            Quiet -> Sizes.margin
        }

    /** This look's colour at rest where it is drawn. */
    val rest: Color
        @Composable @ReadOnlyComposable
        get() = rest(Palette)

    /** This look's colour while pressed where it is drawn. */
    val pressed: Color
        @Composable @ReadOnlyComposable
        get() = pressed(Palette)

    /** This look's text where it is drawn. */
    val text: Color
        @Composable @ReadOnlyComposable
        get() = text(Palette)

    /** This look's border where it is drawn. */
    val border: Color
        @Composable @ReadOnlyComposable
        get() = border(Palette)

    /** This look's ring where it is drawn. */
    val ring: Color
        @Composable @ReadOnlyComposable
        get() = ring(Palette)
}
