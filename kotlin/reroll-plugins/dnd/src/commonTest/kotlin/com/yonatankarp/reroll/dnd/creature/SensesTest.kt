package com.yonatankarp.reroll.dnd.creature

import com.yonatankarp.reroll.dnd.grid.ground.Light
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// How far a creature sees without light. Darkvision sees into Darkness as far as it reaches, Blindsight and
// Truesight likewise, and anyone sees a square in Bright or Dim Light, however far.

private val DARKVISION_60 = Senses(60, 0, 0)

class SensesTest {
    @Test
    fun `plain sight sees a square in dim light far off`() {
        // Given
        val expected = true

        // When
        val actual = Senses.NONE.sees(300, Light.Dim)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plain sight sees a square in bright light far off`() {
        // Given
        val expected = true

        // When
        val actual = Senses.NONE.sees(300, Light.Bright)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `plain sight sees no square in darkness, not even its own`() {
        // Given
        val expected = false

        // When
        val actual = Senses.NONE.sees(0, Light.Dark)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darkvision sees into darkness as far as it reaches`() {
        // Given
        val expected = true

        // When
        val actual = DARKVISION_60.sees(60, Light.Dark)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darkvision sees nothing in darkness a step past its reach`() {
        // Given
        val expected = false

        // When
        val actual = DARKVISION_60.sees(65, Light.Dark)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blindsight sees into darkness as far as it reaches`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(10, 15).map { Senses(0, 10, 0).sees(it, Light.Dark) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `truesight sees into darkness as far as it reaches`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(30, 35).map { Senses(0, 0, 30).sees(it, Light.Dark) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only blindsight reaches where a blinded creature still sees`() {
        // Given
        val expected = listOf(false, false, true, false)

        // When
        val actual = listOf(Senses(60, 0, 0), Senses(0, 0, 60), Senses(0, 10, 0), Senses(0, 10, 0))
            .zip(listOf(5, 5, 10, 15)) { senses, feet -> senses.blindsightReaches(feet) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `blindsight and truesight see the invisible as far as they reach, and darkvision not at all`() {
        // Given
        val expected = listOf(false, true, false, true, false)

        // When
        val actual = listOf(Senses(60, 0, 0), Senses(0, 10, 0), Senses(0, 10, 0), Senses(0, 0, 30), Senses(0, 0, 30))
            .zip(listOf(5, 10, 15, 30, 35)) { senses, feet -> senses.seesInvisibleAt(feet) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no sense reaches less than no feet, darkvision, blindsight or truesight`() {
        // Given
        val expected = List(3) { "A sense reaches no less than 0 feet" }

        // When
        val actual = listOf({ Senses(-5, 0, 0) }, { Senses(0, -5, 0) }, { Senses(0, 0, -5) })
            .map { assertFailsWith<IllegalArgumentException> { it() }.message }

        // Then
        assertEquals(expected, actual)
    }
}
