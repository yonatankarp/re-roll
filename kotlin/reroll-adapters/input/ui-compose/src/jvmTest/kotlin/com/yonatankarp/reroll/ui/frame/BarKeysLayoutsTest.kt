package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import com.yonatankarp.reroll.ui.fixtures.PressedOnTheBar
import com.yonatankarp.reroll.ui.fixtures.SAVE
import java.awt.Component
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import kotlin.test.Test
import kotlin.test.assertEquals

// The bar's keys pressed on a Hebrew keyboard, as each desktop delivers them: the letter typed is Hebrew, and the key is
// named by its place (a Mac, Windows), or not at all where the first layout is Hebrew (Linux), its X key code then the
// only sign of which it is. A key event over the toolkit's own is built only through the constructor its key tests use.
@OptIn(InternalComposeUiApi::class)
class BarKeysLayoutsTest {
    private val intents = PressedOnTheBar()
    private val aRun = GameBar(
        player = null, making = false, shown = true, party = false, rests = false, undoable = false, underWay = true,
        open = null, intents = intents, onSaves = {}, onLeave = {},
    )
    private val window = object : Component() {}

    /** A key pressed with [held], named [named] by the desktop, typing [typing], at the X key code [rawCode]. */
    private fun pressed(held: Int, named: Int, typing: Char, rawCode: Long = 0): androidx.compose.ui.input.key.KeyEvent {
        val desktops = KeyEvent(window, KeyEvent.KEY_PRESSED, 0, held, named, typing, KeyEvent.KEY_LOCATION_STANDARD)
        // Set as the X toolkit sets it; AWT gives no public way to.
        KeyEvent::class.java.getDeclaredField("rawCode").apply { isAccessible = true }.setLong(desktops, rawCode)
        return androidx.compose.ui.input.key.KeyEvent(
            Key(named), KeyEventType.KeyDown, typing.code,
            isCtrlPressed = held == InputEvent.CTRL_DOWN_MASK, isMetaPressed = held == InputEvent.META_DOWN_MASK,
            nativeEvent = desktops,
        )
    }

    @Test
    fun `command with the key in s's place saves on a mac's hebrew keyboard`() {
        // Given
        val dalet = pressed(InputEvent.META_DOWN_MASK, KeyEvent.VK_S, 'ד')
        val expected = listOf(SAVE)

        // When
        barKeys(dalet, aRun)
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with the key in s's place saves where linux cannot name it`() {
        // Given
        val dalet = pressed(InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_UNDEFINED, 'ד', rawCode = 39)
        val expected = listOf(SAVE)

        // When
        barKeys(dalet, aRun)
        val actual = intents.pressed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ctrl with an unnamed key in a place no shortcut has is not taken`() {
        // Given
        val shin = pressed(InputEvent.CTRL_DOWN_MASK, KeyEvent.VK_UNDEFINED, 'ש', rawCode = 38)
        val expected = false

        // When
        val actual = barKeys(shin, aRun)

        // Then
        assertEquals(expected, actual)
    }
}
