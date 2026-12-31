package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// A board 600 pixels wide and 300 tall, its squares 48 across from the top left, and a slip 150 by 24 over the middle of
// the square K4 (10 across, 3 down): over it the slip covers squares 8 to 12 across in row 2, under it the same in row 4.
class SlipPlaceTest {
    private val view = Framing.View(48f, Offset.Zero)
    private val slip = Size(150f, 24f)
    private val k4 = Combat.Square(10, 3)

    @Test
    fun `with nothing over the square its slip stands over it`() {
        // Given
        val expected = false

        // When
        val actual = slipBelow(k4, view, FRAME, slip, taken = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square in the top row has its slip under it where the frames top would cut it off`() {
        // Given
        val expected = true

        // When
        val actual = slipBelow(Combat.Square(4, 0), view, FRAME, slip, taken = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token over the square beside the one pointed at sends the slip under it`() {
        // Given
        val expected = true

        // When
        val actual = slipBelow(k4, view, FRAME, slip, taken = listOf(Combat.Square(9, 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token two rows over leaves the slip over the square`() {
        // Given
        val expected = false

        // When
        val actual = slipBelow(k4, view, FRAME, slip, taken = listOf(Combat.Square(10, 1)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token past the slips width leaves it over the square`() {
        // Given
        val expected = false

        // When
        val actual = slipBelow(k4, view, FRAME, slip, taken = listOf(Combat.Square(7, 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens over and under the square leave the slip over it`() {
        // Given
        val expected = false

        // When
        val actual = slipBelow(k4, view, FRAME, slip, taken = listOf(Combat.Square(9, 2), Combat.Square(11, 4)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token over a square in the bottom row leaves the slip over it as under it the frame would cut it off`() {
        // Given
        val expected = false

        // When
        val actual = slipBelow(Combat.Square(10, 5), view, FRAME, slip, taken = listOf(Combat.Square(10, 4)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square in the leftmost column has its slip moved in to the frames left edge`() {
        // Given
        val expected = 0f

        // When
        val actual = slipAt(Combat.Square(0, 3), view, slip, below = false, FRAME.width).left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square at the frames right edge has its slip moved in to end at that edge`() {
        // Given
        val expected = FRAME.width

        // When
        val actual = slipAt(Combat.Square(12, 3), view, slip, below = false, FRAME.width).right

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip wider than the frame starts at its left edge`() {
        // Given
        val wide = Size(FRAME.width + 100f, 24f)
        val expected = 0f

        // When
        val actual = slipAt(k4, view, wide, below = false, FRAME.width).left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token beside a square in the leftmost column under where its slip is moved in sends the slip under it`() {
        // Given
        val expected = true

        // When
        val actual = slipBelow(Combat.Square(0, 3), view, FRAME, slip, taken = listOf(Combat.Square(3, 2)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token beside a square in the rightmost column under where its slip is moved in sends the slip under it`() {
        // Given
        val expected = true

        // When
        val actual = slipBelow(Combat.Square(12, 3), view, FRAME, slip, taken = listOf(Combat.Square(9, 2)))

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val FRAME = Size(600f, 300f)
    }
}
