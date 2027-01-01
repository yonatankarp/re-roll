package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.unit.IntRect
import com.yonatankarp.reroll.application.port.input.picture.Likeness
import kotlin.test.Test
import kotlin.test.assertEquals

// The square of a picture its face is in: round the face's middle, a share of the picture's width a side, and always
// whole inside the picture, moved in from the edge it would reach past and never larger than the shorter side.
class FaceSquareTest {
    private class Case(val face: Likeness.Face, val width: Int, val height: Int, val square: IntRect)

    @Test
    fun `a face's square is a share of the width round its middle, kept whole inside the picture`() {
        // Given
        val cases = listOf(
            // Inside a tall picture and a wide one: the side is of the width in both.
            Case(Likeness.Face.of(0.5, 0.25, 0.2), 1000, 2000, IntRect(400, 400, 600, 600)),
            Case(Likeness.Face.of(0.5, 0.5, 0.2), 1000, 400, IntRect(400, 100, 600, 300)),
            // Past the left and the top, then past the right and the foot.
            Case(Likeness.Face.of(0.05, 0.01, 0.2), 1000, 2000, IntRect(0, 0, 200, 200)),
            Case(Likeness.Face.of(1.0, 0.99, 0.2), 1000, 2000, IntRect(800, 1800, 1000, 2000)),
            // Wider than the picture is tall: as large as it is tall, still round the face.
            Case(Likeness.Face.of(0.6, 0.5, 0.9), 1000, 400, IntRect(400, 0, 800, 400)),
            // So small it would be no pixel at all.
            Case(Likeness.Face.of(0.0, 0.0, 0.01), 40, 40, IntRect(0, 0, 1, 1)),
        )
        val expected = cases.map { it.square }

        // When
        val actual = cases.map { it.face.squareIn(it.width, it.height) }

        // Then
        assertEquals(expected, actual)
    }
}
