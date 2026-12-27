package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** The scheme the book is drawn in where it is read, set by [BookTheme]. */
val LocalScheme = staticCompositionLocalOf { Scheme.Light }

/** The colours of the page as it is drawn here, by day or in the dark. */
val Palette: Scheme
    @Composable
    @ReadOnlyComposable
    get() = LocalScheme.current
