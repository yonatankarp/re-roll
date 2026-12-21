package com.yonatankarp.reroll.ui.frame

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.window.core.layout.WindowSizeClass

/**
 * How wide the window is, which picks a screen's layout: a phone held upright below 600dp, a tablet from 600dp, and a
 * desktop window or a tablet held sideways from 840dp. A dp looks the same size on every screen.
 */
enum class WidthClass {
    Phone,
    Tablet,
    Desktop,
    ;

    companion object {
        /** The width class of a [window], at Material's breakpoints. */
        fun of(window: WindowSizeClass): WidthClass = when {
            window.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND) -> Desktop
            window.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND) -> Tablet
            else -> Phone
        }

        /** The width class of the window the game is shown in, read by the frame. */
        @Composable
        fun current(): WidthClass = of(currentWindowAdaptiveInfoV2().windowSizeClass)
    }
}

/** The width class the frame read, for the screens inside it. */
val LocalWidthClass = staticCompositionLocalOf { WidthClass.Desktop }
