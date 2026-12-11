package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.key.KeyEvent

/**
 * The frame's keys, as the frame reads them, for a drawer drawn apart from it, such as a phone's sheet, to read them
 * too: whether a key event was one of them, and taken.
 */
val LocalShortcuts = staticCompositionLocalOf<(KeyEvent) -> Boolean> { { false } }
