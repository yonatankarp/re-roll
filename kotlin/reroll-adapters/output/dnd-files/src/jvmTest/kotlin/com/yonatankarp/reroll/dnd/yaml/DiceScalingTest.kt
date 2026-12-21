package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An activation's dice, flat numbers and Hit Point Dice grown by a higher slot or a cantrip's tier.
class DiceScalingTest {
    @Test
    fun `a higher slot adds its dice to the damage a failed save deals`() {
        // Given
        val case = aScalingCase("fireball two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added every second level stop at the most the step allows`() {
        // Given
        val case = aScalingCase("fireball every second level at most twice")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the damage of the step's die grows`() {
        // Given
        val case = aScalingCase("ice storm one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing grows by the step's dice`() {
        // Given
        val case = aScalingCase("cure wounds two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points grow by a flat bonus`() {
        // Given
        val case = aScalingCase("false life two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a modifier's flat bonus grows by the step's`() {
        // Given
        val case = aScalingCase("aid two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus that grows at chosen levels grows once at the first`() {
        // Given
        val case = aScalingCase("magic weapon one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus that grows at chosen levels grows once at each reached`() {
        // Given
        val case = aScalingCase("magic weapon four levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dispelling reaches one more level for each level up`() {
        // Given
        val case = aScalingCase("dispel magic one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dispelling reaches no higher than the ninth level`() {
        // Given
        val case = aScalingCase("dispel magic seven levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that lingers grows with the slot`() {
        // Given
        val case = aScalingCase("acid arrow one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage that lingers stays as it was where only the first damage grows`() {
        // Given
        val case = aScalingCase("vitriolic sphere one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what an area deals later grows with the slot`() {
        // Given
        val case = aScalingCase("spirit guardians two levels up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what each of several areas deals later grows with the slot`() {
        // Given
        val case = aScalingCase("conjure animals one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction's damage grows with the slot`() {
        // Given
        val case = aScalingCase("hellish rebuke one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the damage's own dice grow and not those against certain creatures`() {
        // Given
        val case = aScalingCase("divine smite one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hit point dice healing rolls more dice`() {
        // Given
        val case = aScalingCase("hit point dice healing with more dice")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bonus of dice does not grow by a flat bonus`() {
        // Given
        val case = aScalingCase("a bonus of dice by a flat bonus")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage lingering after a failed save grows with the slot`() {
        // Given
        val case = aScalingCase("damage lingering after a failed save")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added every second level count only the whole steps reached`() {
        // Given
        val case = aScalingCase("fireball every second level below the most")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst's damage grows with the slot`() {
        // Given
        val case = aScalingCase("ice knife one level up")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a creature may choose instead of its save grows with the slot`() {
        // Given
        val case = aScalingCase("a save whose chosen effect heals")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what strikes in a hit's place grows with the slot`() {
        // Given
        val case = aScalingCase("an arrow striking in a hit's place")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step adding no bonus adds none`() {
        // Given
        val case = aScalingCase("a step adding no bonus")
        val expected = shown(case.grown)

        // When
        val actual = scaled(case)

        // Then
        assertEquals(expected, actual)
    }
}
