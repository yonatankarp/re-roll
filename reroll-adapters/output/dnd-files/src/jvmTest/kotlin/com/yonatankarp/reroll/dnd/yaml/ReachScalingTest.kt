package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An activation's darts, targets, area, reach and durations grown by a higher slot or a cantrip's tier, or kept.
class ReachScalingTest {
    @Test
    fun `a spell cast at its own level stays as it is`() {
        // Given
        val case = aScalingCase("fireball at its own level")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step that only reads the slot changes nothing`() {
        // Given
        val case = aScalingCase("fireball by a step that reads only the slot")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot adds darts`() {
        // Given
        val case = aScalingCase("magic missile two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cantrip's tier adds beams`() {
        // Given
        val case = aScalingCase("eldritch blast at its third tier")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot adds creatures to target`() {
        // Given
        val case = aScalingCase("hold person three levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot widens an area`() {
        // Given
        val case = aScalingCase("confusion one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction's reach and range widen where it has no area`() {
        // Given
        val case = aScalingCase("a reaction's reach widened")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `timed effects last the longest duration reached`() {
        // Given
        val case = aScalingCase("bestow curse two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `timed effects last the longest duration reached among several`() {
        // Given
        val case = aScalingCase("bestow curse five levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack lasts longer only in what a hit does`() {
        // Given
        val case = aScalingCase("a spell attack lasting longer on a hit only")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }
}
