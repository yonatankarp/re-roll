package com.yonatankarp.reroll.dnd.action

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// How far an attack reaches: 5 feet at least, a long range only beyond its normal one, and melee out to 10 feet.

class AttackRangeTest {
    @Test
    fun `an attack reaching 4 feet cannot be built`() {
        // Given
        val expected = "An attack reaches at least 5 feet, not 4"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Attack.Range(4, normal = null) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long range starting at the farthest reach cannot be built`() {
        // Given
        val expected = "A long range starts at 5 feet or more and short of the farthest reach, not at 80 of 80"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Attack.Range(80, normal = 80) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long range starting under 5 feet cannot be built`() {
        // Given
        val expected = "A long range starts at 5 feet or more and short of the farthest reach, not at 4 of 80"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Attack.Range(80, normal = 4) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shortest reach and the shortest long range are kept`() {
        // Given: a touch, and a made-up throw of 5 feet out to 10
        val expected = listOf(5 to null, 10 to 5)

        // When
        val actual = listOf(Attack.Range(5, normal = null), Attack.Range(10, normal = 5)).map { it.feet to it.normal }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack is melee out to 10 feet and ranged beyond`() {
        // Given
        val table = listOf(5 to true, 10 to true, 15 to false, 80 to false)
        val expected = table.map { it.second }

        // When
        val actual = table.map { (feet, _) -> Attack.Range(feet, normal = null).isMelee }

        // Then
        assertEquals(expected, actual)
    }
}
