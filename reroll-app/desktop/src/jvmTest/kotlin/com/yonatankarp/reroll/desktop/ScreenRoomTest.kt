package com.yonatankarp.reroll.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.preferences.Preferences
import java.awt.Dimension
import kotlin.test.Test
import kotlin.test.assertEquals

// The window fitted to the screen it opens on.
class ScreenRoomTest {
    @Test
    fun `a size kept on a larger screen opens cut to this screen's room`() {
        // Given
        val room = ScreenRoom(1000, 700)
        val expected = DpSize(1000.dp, 700.dp)

        // When
        val actual = room.opening(Preferences.Window(1600, 1000))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first time the game opens at its own size where the screen has room for it`() {
        // Given
        val room = ScreenRoom(1920, 1080)
        val expected = DpSize(FIRST_WIDTH.dp, FIRST_HEIGHT.dp)

        // When
        val actual = room.opening(null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the window may be made as small as a phone's width and three lines where the screen has room`() {
        // Given
        val room = ScreenRoom(1920, 1080)
        val expected = Dimension(Preferences.Window.NARROWEST, Preferences.Window.SHORTEST)

        // When
        val actual = room.least()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a screen smaller than the least window the screen wins, opening and at its smallest`() {
        // Given
        val room = ScreenRoom(320, 400)
        val expected = DpSize(320.dp, 400.dp) to Dimension(320, 400)

        // When
        val actual = room.opening(null) to room.least()

        // Then
        assertEquals(expected, actual)
    }
}
