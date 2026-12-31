package com.yonatankarp.reroll.application.port.input.picture

import kotlin.test.Test
import kotlin.test.assertEquals

// A face in a picture has its middle in the picture, its edges included, and a side of some of the picture's width and
// no more than all of it.
class LikenessFaceTest {
    private class Case(val x: Double, val y: Double, val size: Double, val isOne: Boolean)

    @Test
    fun `a face is one only with its middle in the picture and its side over nothing and at most the picture's width`() {
        // Given
        val cases = listOf(
            Case(0.0, 0.0, 1.0, true),
            Case(1.0, 1.0, 0.01, true),
            Case(-0.01, 0.5, 0.2, false),
            Case(1.01, 0.5, 0.2, false),
            Case(0.5, -0.01, 0.2, false),
            Case(0.5, 1.01, 0.2, false),
            Case(0.5, 0.5, 0.0, false),
            Case(0.5, 0.5, 1.01, false),
        )
        val expected = cases.map { it.isOne }

        // When
        val actual = cases.map { Likeness.Face.parse(it.x, it.y, it.size) != null }

        // Then
        assertEquals(expected, actual)
    }
}
