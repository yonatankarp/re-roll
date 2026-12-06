package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DndStateTest {
    @Test
    fun `an event changes only its own actor`() {
        // Given
        val state = DndState(listOf(aFighterAt(hp = 3), aGoblinAt(hp = 7, tempHp = 2)))
        val expected = DndState(listOf(aDyingFighter(tempHp = 9), aGoblinAt(hp = 7, tempHp = 2)))

        // When
        val actual = state.apply(damage(5)).apply(temporaryHitPoints(9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an event for an actor not in the state fails`() {
        // Given
        val state = DndState(listOf(aFighterAt(hp = 10)))
        val expected = "Unknown actor nobody"

        // When
        val actual = assertFailsWith<IllegalStateException> { state.apply(damage(1, to = ActorId("nobody"))) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two actors cannot share an id`() {
        // Given
        val actors = listOf(aFighterAt(hp = 10), aGoblinAt(hp = 7), aFighterAt(hp = 3))
        val expected = "Two actors share an id"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndState(actors) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `applying an event leaves the state it was applied to as it was`() {
        // Given
        val state = DndState(listOf(aFighterAt(hp = 4), aGoblinAt(hp = 7)))
        val expected = DndState(listOf(aFighterAt(hp = 4), aGoblinAt(hp = 7)))
        val expectedAfter = DndState(listOf(aDyingFighter(), aGoblinAt(hp = 7)))

        // When
        val actualAfter = state.apply(damage(6))
        val actual = state

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedAfter, actualAfter)
    }

    @Test
    fun `states with the same actors are equal whatever their order`() {
        // Given
        val expected = DndState(listOf(aFighterAt(hp = 10), aGoblinAt(hp = 7)))
        val expectedHash = expected.hashCode()

        // When
        val actual = DndState(listOf(aGoblinAt(hp = 7), aFighterAt(hp = 10)))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `states whose actors differ are not equal`() {
        // Given
        val expected = DndState(listOf(aFighterAt(hp = 9), aGoblinAt(hp = 7)))

        // When
        val actual = DndState(listOf(aGoblinAt(hp = 7), aFighterAt(hp = 10)))

        // Then
        assertNotEquals(expected, actual)
    }
}
