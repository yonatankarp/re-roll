package com.yonatankarp.reroll.ui.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// The total rising out of the roll, frame by frame: the bonus flying onto the die while it shows the roll, then the
// face counting a whole number at a time to the total; nothing rising where nothing was added.
class RiseTest {
    @Test
    fun `the dagger's 13 rises to 19 as the 6 flies in and the face counts`() {
        // Given
        val table = listOf(
            0f to Rise(0f, 13),
            0.2f to Rise(0.5f, 13),
            0.4f to Rise(1f, 13),
            0.7f to Rise(1f, 16),
            0.9f to Rise(1f, 18),
            1f to Rise(1f, 19),
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (rise, _) -> Rise.of(13, 19, rise) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with a penalty counts down to its total`() {
        // Given
        val expected = Rise(1f, 9)

        // When
        val actual = Rise.of(11, 7, 0.7f)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with nothing added shows its roll from the first frame`() {
        // Given
        val expected = Rise(1f, 13)

        // When
        val actual = Rise.of(13, 13, 0f)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll that tells nothing added shows its roll from the first frame`() {
        // Given
        val expected = Rise(1f, 5)

        // When
        val actual = Rise.of(5, null, 0f)

        // Then
        assertEquals(expected, actual)
    }
}
