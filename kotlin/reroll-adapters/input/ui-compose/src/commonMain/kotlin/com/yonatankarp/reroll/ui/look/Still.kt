package com.yonatankarp.reroll.ui.look

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether the player's system asks for less motion: then nothing moves or fades in, and each page, painting, card and
 * drawer is drawn whole from its first frame. [BookTheme] provides it; none by default.
 */
val LocalStill = staticCompositionLocalOf { false }
