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
 * The Player's Handbook page over Material 3: Material's components, with the [Palette], the book's type and our
 * shapes in place of its own, the page drawn in the [dark] scheme when asked, and by day otherwise. Material's ripple is off; a button shows it is pressed by darkening ([BookButton]). Material's 48dp
 * minimum touch area stays on.
 */
@Composable
fun BookTheme(dark: Boolean = false, content: @Composable () -> Unit) {
    val scheme = if (dark) Scheme.Dark else Scheme.Light
    val colours = if (dark) darkColorScheme().over(scheme) else lightColorScheme().over(scheme)
    MaterialTheme(colorScheme = colours, typography = bookType(Faces.read(), scheme), shapes = shapes) {
        CompositionLocalProvider(LocalScheme provides scheme, LocalRippleConfiguration provides null, content = content)
    }
}

/** Material's colours of the page, each taken from [scheme]. */
private fun ColorScheme.over(scheme: Scheme) = copy(
    primary = scheme.accent,
    onPrimary = scheme.accentInk,
    background = scheme.parchment,
    onBackground = scheme.ink,
    surface = scheme.panel,
    onSurface = scheme.ink,
    surfaceContainerLow = scheme.panel,
    surfaceContainerHigh = scheme.panel,
    onSurfaceVariant = scheme.muted,
    outline = scheme.edge,
    outlineVariant = scheme.gold,
    scrim = scheme.ink,
)

// Small for a button, medium for a card, large for a drawer beside the page, rounded only where it stands free of the
// window's edges.
private val shapes = Shapes(small = RoundedCornerShape(6.dp), medium = RoundedCornerShape(8.dp), large = RoundedCornerShape(bottomStart = 8.dp))
