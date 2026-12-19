package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

/**
 * The Player's Handbook over Material 3: Material's components, with the [Palette], the book's type and our shapes in
 * place of its own, the book drawn by candlelight ([dark]) when asked, and by day otherwise. Material's ripple is off; a button shows it is pressed by darkening ([BookButton]). Material's 48dp
 * minimum touch area stays on. Where the system asks for less motion ([still]), nothing moves: the book's own animations
 * read it through [LocalStill], and Material's components move by [StillMotion].
 */
@Composable
fun BookTheme(dark: Boolean = false, still: Boolean = false, content: @Composable () -> Unit) {
    val scheme = if (dark) Scheme.Dark else Scheme.Light
    val colours = if (dark) darkColorScheme().over(scheme) else lightColorScheme().over(scheme)
    val motion = if (still) StillMotion else MaterialTheme.motionScheme
    MaterialTheme(colorScheme = colours, motionScheme = motion, typography = bookType(Faces.read(), scheme), shapes = shapes) {
        CompositionLocalProvider(LocalScheme provides scheme, LocalStill provides still, LocalRippleConfiguration provides null, content = content)
    }
}

/** Material's colours of the page, each taken from [scheme]. */
private fun ColorScheme.over(scheme: Scheme) = copy(
    primary = scheme.fill,
    onPrimary = scheme.accentInk,
    background = scheme.parchment,
    onBackground = scheme.ink,
    surface = scheme.panel,
    onSurface = scheme.ink,
    surfaceContainerLow = scheme.panel,
    surfaceContainerHigh = scheme.panel,
    onSurfaceVariant = scheme.muted,
    outline = scheme.edge,
    outlineVariant = scheme.cardEdge,
    scrim = scheme.ink,
)

private val RADIUS = 4.dp

// The book's one small radius: a field and a card, and a folio beside the page, rounded only on its leading edge, where
// it stands free of the window's.
private val shapes = Shapes(
    small = RoundedCornerShape(RADIUS),
    medium = RoundedCornerShape(RADIUS),
    large = RoundedCornerShape(topStart = RADIUS, bottomStart = RADIUS),
)
