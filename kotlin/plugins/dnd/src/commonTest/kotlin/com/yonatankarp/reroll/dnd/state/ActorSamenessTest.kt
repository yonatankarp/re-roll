package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ActorSamenessTest {
    @Test
    fun `two creatures alike in everything are the same`() {
        // Given
        val prone = listOf(conditionFrom(Condition.Prone))
        val expected = hero(hp = 3, effects = prone, exhaustion = 2)
        val expectedHash = expected.hashCode()

        // When
        val actual = hero(hp = 3, effects = prone, exhaustion = 2)
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `two creatures with different effects are not the same`() {
        // Given
        val expected = hero(effects = listOf(conditionFrom(Condition.Prone)))

        // When
        val actual = hero(effects = listOf(conditionFrom(Condition.Poisoned)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two creatures with different exhaustion are not the same`() {
        // Given
        val expected = hero(exhaustion = 1)

        // When
        val actual = hero(exhaustion = 2)

        // Then
        assertNotEquals(expected, actual)
    }
}
