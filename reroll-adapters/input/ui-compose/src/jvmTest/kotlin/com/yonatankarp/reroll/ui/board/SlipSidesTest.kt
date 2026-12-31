package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// A board 600 pixels wide and 300 tall, its squares 48 across from the top left, and a slip 150 by 24 beside the square
// F4 (5 across, 3 down, its corner at 240,144): over it the slip spans 189 to 339 across and 120 to 144 down, under it
// 192 to 216 down, left of it 90 to 240 across and right of it 288 to 438, both 156 to 180 down.
class SlipSidesTest {
    private val view = Framing.View(48f, Offset.Zero)
    private val slip = Size(150f, 24f)
    private val f4 = Combat.Square(5, 3)

    @Test
    fun `with nothing around the square its slip stands over it`() {
        // Given
        val expected = Rect(189f, 120f, 339f, 144f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = emptyList(), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token over the square sends its slip under it`() {
        // Given
        val expected = Rect(189f, 192f, 339f, 216f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = listOf(Combat.Square(5, 2)), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens over and under the square send its slip to its left`() {
        // Given
        val expected = Rect(90f, 156f, 240f, 180f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = listOf(Combat.Square(5, 2), Combat.Square(5, 4)), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens over, under and left of the square send its slip to its right`() {
        // Given
        val expected = Rect(288f, 156f, 438f, 180f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = listOf(Combat.Square(5, 2), Combat.Square(5, 4), Combat.Square(3, 3)), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens on every side of the square leave its slip over it`() {
        // Given
        val expected = Rect(189f, 120f, 339f, 144f)
        val around = listOf(Combat.Square(5, 2), Combat.Square(5, 4), Combat.Square(3, 3), Combat.Square(7, 3))

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = around, never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the zoom buttons over the square send its slip under it, though nothing else is near`() {
        // Given
        val zooms = Rect(200f, 100f, 300f, 130f)
        val expected = Rect(189f, 192f, 339f, 216f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = emptyList(), never = listOf(zooms))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with tokens on every side the slip covers a token rather than the zoom buttons`() {
        // Given
        val zooms = Rect(200f, 100f, 300f, 130f)
        val around = listOf(Combat.Square(5, 2), Combat.Square(5, 4), Combat.Square(3, 3), Combat.Square(7, 3))
        val expected = Rect(189f, 192f, 339f, 216f)

        // When
        val actual = slipPlace(f4, view, FRAME, slip, taken = around, never = listOf(zooms))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square in the leftmost column with tokens over and under it has its slip to its right, its left being off the board`() {
        // Given
        val expected = Rect(48f, 156f, 198f, 180f)

        // When
        val actual = slipPlace(Combat.Square(0, 3), view, FRAME, slip, taken = listOf(Combat.Square(1, 2), Combat.Square(1, 4)), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip taller than a square in the lowest row stands beside it no lower than the board's foot`() {
        // Given
        val tall = Size(150f, 80f)
        val expected = Rect(90f, 220f, 240f, 300f)

        // When
        val actual = slipPlace(Combat.Square(5, 5), view, FRAME, tall, taken = listOf(Combat.Square(5, 4)), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip wider than the board fits no side of the square and stands over it, as before`() {
        // Given
        val wide = Size(FRAME.width + 100f, 24f)
        val expected = Rect(0f, 120f, 700f, 144f)

        // When
        val actual = slipPlace(f4, view, FRAME, wide, taken = emptyList(), never = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val FRAME = Size(600f, 300f)
    }
}
