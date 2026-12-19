package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How a [BookButton] looks: its colours at rest and pressed, or with the keyboard's focus, which looks as a pointer
 * resting on it does; its text; its border and the border's width; and its ring, drawn a little outside it while it
 * has the keyboard's focus, standing out at 3:1 from the ground it stands on; each in the scheme the page is drawn in.
 */
enum class ButtonLook {
    /** The page's one next step, filled with oxblood. */
    Filled,

    /** Any other button on the page: oxblood words in an outline. */
    Plain,

    /** A button on the leather bar. */
    Leather,

    /** A button that deletes what cannot be brought back: danger's words in its outline, never the one to prefer. */
    Destructive,

    /** A quiet way elsewhere, such as Back: oxblood words alone, no outline. */
    Text,
    ;

    /** This look's colour at rest in [scheme]. */
    fun rest(scheme: Scheme): Color = when (this) {
        Filled -> scheme.fill
        Plain, Destructive, Text -> Color.Transparent
        Leather -> scheme.leatherRaised
    }

    /** This look's colour while pressed or focused in [scheme]. */
    fun pressed(scheme: Scheme): Color = when (this) {
        Filled -> scheme.fillPressed
        Plain, Text -> scheme.wash
        Destructive -> scheme.dangerWash
        // Pressed, a disc on the bar sinks to the leather itself.
        Leather -> scheme.leather
    }

    /** This look's text in [scheme]. */
    fun text(scheme: Scheme): Color = when (this) {
        Filled -> scheme.accentInk
        Plain, Text -> scheme.accent
        Leather -> scheme.leatherInk
        Destructive -> scheme.danger
    }

    /** This look's border at rest in [scheme]. */
    fun border(scheme: Scheme): Color = when (this) {
        Filled -> scheme.fillEdge
        Plain -> scheme.label
        Leather -> scheme.leatherRing
        Destructive -> scheme.danger
        Text -> Color.Transparent
    }

    /** This look's border while focused in [scheme], as a pointer resting on it lights it. */
    fun lit(scheme: Scheme): Color = when (this) {
        Filled -> scheme.fillEdge
        Plain -> scheme.label
        Leather -> scheme.gold
        Destructive -> scheme.danger
        Text -> Color.Transparent
    }

    /** This look's ring, with the keyboard's focus, in [scheme]. */
    fun ring(scheme: Scheme): Color = when (this) {
        Filled, Plain, Destructive, Text -> scheme.focus
        Leather -> scheme.focusDark
    }

    /** How wide this look's border is. */
    val borderWidth: Dp
        get() = when (this) {
            Filled, Leather -> Sizes.line
            Plain, Destructive -> Sizes.control
            Text -> 0.dp
        }

    /** The least width of a button of this look: a page's step has room for its words, a bar's button only a fingertip. */
    val least: Dp
        get() = when (this) {
            Filled -> Sizes.button
            Plain, Leather, Destructive, Text -> Sizes.fingertip
        }

    /** How far a button of this look keeps its words in from its sides: a bar's buttons closer, so a phone's bar holds the game's name whole. */
    val inset: Dp
        get() = when (this) {
            Filled, Plain, Destructive -> Sizes.margin
            Leather, Text -> Sizes.near
        }

    /** This look's colour at rest where it is drawn. */
    val rest: Color @Composable @ReadOnlyComposable get() = rest(Palette)

    /** This look's colour while pressed where it is drawn. */
    val pressed: Color @Composable @ReadOnlyComposable get() = pressed(Palette)

    /** This look's text where it is drawn. */
    val text: Color @Composable @ReadOnlyComposable get() = text(Palette)

    /** This look's border at rest where it is drawn. */
    val border: Color @Composable @ReadOnlyComposable get() = border(Palette)

    /** This look's border while focused where it is drawn. */
    val lit: Color @Composable @ReadOnlyComposable get() = lit(Palette)

    /** This look's ring where it is drawn. */
    val ring: Color @Composable @ReadOnlyComposable get() = ring(Palette)
}
