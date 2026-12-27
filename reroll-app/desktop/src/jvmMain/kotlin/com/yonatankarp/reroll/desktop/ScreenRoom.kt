package com.yonatankarp.reroll.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.preferences.Preferences
import java.awt.Dimension

/**
 * The room a screen leaves for the game's window, [width] by [height]. The window opens no larger than the room, so a
 * size kept on a larger screen still opens whole, and may be made as small as a phone's width and three lines of a
 * scene, or as the room where the screen is smaller still.
 */
class ScreenRoom(private val width: Int, private val height: Int) {
    /** The size to open at: the one [kept], else the first time's, cut to the room. */
    fun opening(kept: Preferences.Window?): DpSize =
        DpSize(minOf(kept?.width ?: FIRST_WIDTH, width).dp, minOf(kept?.height ?: FIRST_HEIGHT, height).dp)

    /** The least the window may be made. */
    fun least(): Dimension = Dimension(minOf(Preferences.Window.NARROWEST, width), minOf(Preferences.Window.SHORTEST, height))
}

/** The window's size the first time the game is played. */
internal const val FIRST_WIDTH = 1280
internal const val FIRST_HEIGHT = 800
