package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// What each kind of effect gains from a step, and what it keeps.
class EffectScalingTest {
    @Test
    fun `life drained into healing grows by the step's dice`() {
        // Given
        val case = aScalingCase("life drained into healing")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage taken off grows by the step's dice`() {
        // Given
        val case = aScalingCase("damage taken off by dice")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage taken off with no amount stays as it is`() {
        // Given
        val case = aScalingCase("damage taken off with no amount")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points given on a miss grow by the step's dice`() {
        // Given
        val case = aScalingCase("a spell attack healing on a miss")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damage bonus stays as it is by dice alone`() {
        // Given
        val case = aScalingCase("a flat damage bonus by dice alone")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus keeps what it adds when its flat part grows`() {
        // Given
        val case = aScalingCase("temporary hit points with a bonus that adds a modifier")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dispelling reaches no higher by dice alone`() {
        // Given
        val case = aScalingCase("dispel magic by dice alone")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit point dice healing rolls no more dice by dice alone`() {
        // Given
        val case = aScalingCase("hit point dice healing by dice alone")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die written with no count grows from none`() {
        // Given
        val case = aScalingCase("a die written with no count")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `empty dice text adds no dice`() {
        // Given
        val case = aScalingCase("cure wounds by empty dice text")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that lingers grows where the step's initial is false`() {
        // Given
        val case = aScalingCase("vitriolic sphere one level up by a step whose initial is false")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing on a made save grows by the step's dice`() {
        // Given
        val case = aScalingCase("a save healing on a success")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a modifier's bonus keeps what it adds when it grows`() {
        // Given
        val case = aScalingCase("a modifier's bonus that adds a modifier")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `empty dice text adds no dice to an amount with none`() {
        // Given
        val case = aScalingCase("temporary hit points by empty dice text")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a modifier's bonus written with no flat part grows from none`() {
        // Given
        val case = aScalingCase("a modifier's bonus written with no flat part")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }
}
