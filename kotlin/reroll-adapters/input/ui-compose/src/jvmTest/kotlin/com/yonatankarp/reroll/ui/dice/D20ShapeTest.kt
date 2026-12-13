package com.yonatankarp.reroll.ui.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// The d20 as a solid: numbered as a d20 is, and turned at rest to show the face rolled.
class D20ShapeTest {
    @Test
    fun `the die at rest shows each face it is turned to show`() {
        // Given: a die's faces, each the face it should show.
        val expected = (1..20).toList()

        // When
        val actual = expected.map { face -> D20Shape.showing(D20Shape.settledShowing(face)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die thrown all the way has come to rest on the face rolled`() {
        // Given
        val expected = (1..20).toList()

        // When
        val actual = expected.map { face -> D20Shape.showing(D20Shape.tumbling(face, thrown = 1f)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the die has twenty faces numbered once each`() {
        // Given
        val expected = (1..20).toList()

        // When
        val actual = D20Shape.faces.map { it.number }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opposite faces add up to twenty one`() {
        // Given
        val expected = List(20) { 21 }

        // When
        val actual = D20Shape.faces.map { face ->
            face.number + D20Shape.faces.minBy { (it.middle + face.middle).length }.number
        }

        // Then
        assertEquals(expected, actual)
    }
}
