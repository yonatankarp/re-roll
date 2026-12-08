package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class D20FaceTest {
    @Test
    fun `a d20 shows every face from 1 to 20`() {
        // Given
        val expected = (1..20).toList()

        // When
        val actual = expected.map { D20Face.of(it).value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no d20 shows 0`() {
        // Given
        val shown = 0

        // When
        val actual = D20Face.parse(shown)

        // Then
        assertNull(actual)
    }

    @Test
    fun `no d20 shows 21`() {
        // Given
        val shown = 21

        // When
        val actual = D20Face.parse(shown)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a face no d20 shows is refused by name`() {
        // Given
        val expected = "A d20 shows 1 to 20, not 21"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { D20Face.of(21) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `faces compare by their number`() {
        // Given
        val faces = listOf(face(19), face(20), face(1), face(2))
        val expected = listOf(face(1), face(2), face(19), face(20))

        // When
        val actual = faces.sorted()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the natural 1 and the natural 20 are the lowest and highest faces`() {
        // Given
        val expected = listOf(face(1), face(20))

        // When
        val actual = listOf(D20Face.ONE, D20Face.TWENTY)

        // Then
        assertEquals(expected, actual)
    }
}
