package com.yonatankarp.reroll.ui.fixtures

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.IntSize

/** The window the game is told it is in, [width] pixels wide, which a test makes wider or narrower as a player would. */
class StretchedWindow(width: Int, private val height: Int) : WindowInfo {
    var width by mutableIntStateOf(width)

    override val isWindowFocused = true

    override val containerSize: IntSize
        get() = IntSize(width, height)
}
