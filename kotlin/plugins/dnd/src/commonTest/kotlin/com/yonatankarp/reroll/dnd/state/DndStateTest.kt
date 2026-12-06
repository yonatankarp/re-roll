package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DndStateTest {
    @Test
    fun `an event changes only its own creature`() {
        // Given: the other creature has temporary hit points, death saves, an effect and exhaustion to lose
        val other = foe(
            tempHp = 2, successes = 1, failures = 2, effects = listOf(conditionFrom(Condition.Prone, caster = HERO)),
            exhaustion = 1,
        )
        val state = DndState(listOf(hero(hp = 3), other))
        val expected = DndState(listOf(aDyingHero(), other))

        // When
        val actual = state.apply(damaged(HERO, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `applying an event leaves the state it was applied to as it was`() {
        // Given
        val state = DndState(listOf(hero(hp = 4), foe()))
        val expected = DndState(listOf(hero(hp = 4), foe()))

        // When
        state.apply(damaged(HERO, 6))
        val actual = state

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an event for a creature not in the state fails`() {
        // Given
        val state = DndState(listOf(hero()))
        val expected = "Unknown actor nobody"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            state.apply(damaged(ActorId("nobody"), 1))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two creatures cannot share an id`() {
        // Given
        val actors = listOf(hero(), foe(), hero(hp = 3))
        val expected = "Two actors share an id"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndState(actors) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `states with the same creatures are equal whatever their order`() {
        // Given
        val expected = DndState(listOf(hero(), foe()))
        val expectedHash = expected.hashCode()

        // When
        val actual = DndState(listOf(foe(), hero()))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `states whose creatures differ are not equal`() {
        // Given
        val expected = DndState(listOf(hero(hp = 9), foe()))

        // When
        val actual = DndState(listOf(foe(), hero()))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `states with different gold are not the same`() {
        // Given
        val expected = DndState(listOf(hero()), gold(1))

        // When
        val actual = DndState(listOf(hero()), gold(2))

        // Then
        assertNotEquals(expected, actual)
    }
}
