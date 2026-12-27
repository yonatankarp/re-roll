package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Which part of an activation a step reaches, and how many times it counts.
class StepScalingTest {
    @Test
    fun `dice added every second level with no most count every whole step`() {
        // Given
        val case = aScalingCase("fireball every second level with no most")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast below its level stays as it is`() {
        // Given
        val case = aScalingCase("hold person at a lower level")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step that reads the slot changes nothing even where it names targets`() {
        // Given
        val case = aScalingCase("hold person by a step reading only the slot that names targets too")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a duration not yet reached changes nothing`() {
        // Given
        val case = aScalingCase("hunter's mark one level up, short of its first longer duration")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an automatic spell's timed effects last longer`() {
        // Given
        val case = aScalingCase("hunter's mark two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save's timed effects on a failure and a success last longer and others do not`() {
        // Given
        val case = aScalingCase("a save whose timed effects and others last longer")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wider area changes nothing for a spell with neither area nor reach`() {
        // Given
        val case = aScalingCase("a wider area for a spell with neither area nor reach")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more targets change nothing for a spell with neither darts nor creatures`() {
        // Given
        val case = aScalingCase("fireball by a step adding targets")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus at a level not reached changes nothing`() {
        // Given
        val case = aScalingCase("cure wounds by a bonus at a level not reached")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what an area does to the creature it holds grows with the slot`() {
        // Given
        val case = aScalingCase("conjure elemental one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wider area changes nothing for a reaction with no reach`() {
        // Given
        val case = aScalingCase("hellish rebuke by a wider area")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus at a level not reached adds no bonus to healing`() {
        // Given
        val case = aScalingCase("a heal by a bonus at a level not reached")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what an area does only to the creature it holds grows with the slot`() {
        // Given
        val case = aScalingCase("an area that only acts on the creature it holds")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wider area changes nothing for a reaction's reach where it names no range`() {
        // Given
        val case = aScalingCase("a reaction's reach widened where it names no range")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }
}
