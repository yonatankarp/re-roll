package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import kotlin.test.Test
import kotlin.test.assertEquals

// A key event with the character it types is built only through the toolkit's own constructor, which its key tests use.
@OptIn(InternalComposeUiApi::class)
class NumberKeysTest {
    private val numbers = NumberKeys()

    /** [key] pressed, typing [typing], with Alt, Ctrl, ⌘ or Shift held as said. */
    private fun pressed(key: Key, typing: Char, alt: Boolean = false, ctrl: Boolean = false, meta: Boolean = false, shift: Boolean = false) =
        KeyEvent(key, KeyEventType.KeyDown, typing.code, isCtrlPressed = ctrl, isMetaPressed = meta, isAltPressed = alt, isShiftPressed = shift)

    /** [key] let go, which typed [typing]. */
    private fun letGo(key: Key, typing: Char) = KeyEvent(key, KeyEventType.KeyUp, typing.code)

    private val threeOnTheRow = pressed(Key.Three, '3')

    @Test
    fun `a digit typed on the number pad picks by the digit`() {
        // Given
        val expected = 3

        // When
        val actual = numbers.picked(pressed(Key.NumPad3, '3'))

        // Then
        assertEquals(expected, actual)
    }

    // AZERTY's top row types & é " ' unshifted.
    @Test
    fun `a key of the digit row picks by its place though it types another character`() {
        // Given
        val expected = 1

        // When
        val actual = numbers.picked(pressed(Key.One, '&'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `zero picks nothing`() {
        // Given
        val expected = null

        // When
        val actual = numbers.picked(pressed(Key.Zero, '0'))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a digit held down picks once however often it repeats`() {
        // Given
        val expected = listOf(3, null, null)

        // When
        val actual = List(3) { numbers.picked(threeOnTheRow) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a digit let go picks again when pressed again`() {
        // Given
        val expected = listOf(3, null, 3)

        // When
        val actual = listOf(numbers.picked(threeOnTheRow), numbers.picked(letGo(Key.Three, '3')), numbers.picked(threeOnTheRow))

        // Then
        assertEquals(expected, actual)
    }

    // Each held key belongs to other shortcuts, such as Ctrl or ⌘ with a digit, which the platform may take.
    @Test
    fun `no digit picks with alt ctrl command or shift held`() {
        // Given
        val held = listOf(
            pressed(Key.Three, '3', alt = true) to null,
            pressed(Key.Three, '3', ctrl = true) to null,
            pressed(Key.Three, '3', meta = true) to null,
            pressed(Key.Three, '#', shift = true) to null,
        )
        val expected = held.map { (_, picks) -> picks }

        // When
        val actual = held.map { (key, _) -> NumberKeys().picked(key) }

        // Then
        assertEquals(expected, actual)
    }
}
