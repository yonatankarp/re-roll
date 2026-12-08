package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a shipped spell's activation does something, whether the rules cast it or not.
class SpellActsTest {
    private fun acts(id: String): Boolean = shipped<SpellEntry>("srd52:spell/$id").acts

    @Test
    fun `a spell with no activation only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("arcane-lock")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell dealing damage on a failed save acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("burning-hands")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell filling a place acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("antilife-shell")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell whose only effect is none the game counts only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("plane-shift")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell blinding a creature that fails its save acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("color-spray")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell lifting a creature that fails its save only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("levitate")

        // Then
        assertEquals(expected, actual)
    }
}
