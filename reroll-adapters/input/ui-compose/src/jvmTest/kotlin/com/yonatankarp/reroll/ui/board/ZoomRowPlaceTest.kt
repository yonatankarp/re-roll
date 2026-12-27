package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.yonatankarp.reroll.application.port.input.shown.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

// A phone's board 400 by 300 pixels, its squares 48 across from the top left, and its row of zoom buttons 160 by 48,
// 8 in from the edges: at the bottom right it covers squares 4 to 8 across in rows 5 and 6, at the top right rows 0
// and 1, and on the left squares 0 to 3.
class ZoomRowPlaceTest {
    private val frame = Size(400f, 300f)
    private val row = Size(160f, 48f)
    private val view = Framing.View(48f, Offset.Zero)

    @Test
    fun `with no token in its way the row stands at the bottom right`() {
        // Given
        val expected = Alignment.BottomEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(10, 10)), picked = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token at the bottom right sends the row to the top right`() {
        // Given
        val expected = Alignment.TopEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 5)), picked = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens at both right corners send the row to the bottom left`() {
        // Given
        val expected = Alignment.BottomStart

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 5), Combat.Square(8, 0)), picked = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tokens at three corners send the row to the top left`() {
        // Given
        val expected = Alignment.TopStart

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 5), Combat.Square(8, 0), Combat.Square(0, 6)), picked = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token just past the rows top edge leaves it where it is`() {
        // Given
        val expected = Alignment.BottomEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 4)), picked = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every corner covered the row stands at the head clear of the fighter picked in the lower half`() {
        // Given
        val expected = Alignment.TopEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, EVERY_CORNER, picked = Combat.Square(1, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every corner covered and the fighter picked in the upper half the row stands at the foot`() {
        // Given
        val expected = Alignment.BottomEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, EVERY_CORNER, picked = Combat.Square(1, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip drawn under a square in the top row at the top right sends the row on to the bottom left`() {
        // Given
        val underTheTopRow = Rect(250f, 48f, 400f, 72f)
        val expected = Alignment.BottomStart

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 5)), picked = null, shown = listOf(underTheTopRow))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slip clear of the top right leaves the row there`() {
        // Given
        val onTheLeft = Rect(10f, 48f, 160f, 72f)
        val expected = Alignment.TopEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, listOf(Combat.Square(6, 5)), picked = null, shown = listOf(onTheLeft))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way's button beside a square in the bottom right corner sends the row on to the top right`() {
        // Given
        val square = Combat.Square(7, 5)
        val button = Size(80f, 48f).let { size -> Rect(shorterWayAt(view.corner(square), view.side, size, frame), size) }
        val expected = Alignment.TopEnd

        // When
        val actual = zoomRowAt(frame, row, INSET, view, emptyList(), picked = null, shown = listOf(button))

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val INSET = 8f
        val EVERY_CORNER = listOf(Combat.Square(6, 5), Combat.Square(6, 0), Combat.Square(1, 5), Combat.Square(1, 0))
    }
}
