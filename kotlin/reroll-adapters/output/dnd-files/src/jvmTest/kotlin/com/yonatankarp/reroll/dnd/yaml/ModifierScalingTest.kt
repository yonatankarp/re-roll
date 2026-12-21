package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What a modifier adds to hits, damage, moving and striking back, grown by a higher slot or a cantrip's tier.
class ModifierScalingTest {
    @Test
    fun `an extra hit's damage and the pieces of a quiver grow`() {
        // Given
        val case = aScalingCase("a quiver's extra hits")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage bonus grows by its dice and its flat bonus`() {
        // Given
        val case = aScalingCase("a flat damage bonus")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what strikes back grows with the warding`() {
        // Given
        val case = aScalingCase("cold that strikes back")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage for moving grows with the tier`() {
        // Given
        val case = aScalingCase("thunder for moving")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }
}
