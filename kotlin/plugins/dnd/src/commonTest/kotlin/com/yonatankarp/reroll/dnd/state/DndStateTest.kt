package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DndStateTest {
    @Test
    fun `an event changes only its own creature`() {
        // Given
        val other = aFoeWithEverythingToLose()
        val state = DndState(listOf(hero(hp = 3), other))
        val expected = DndState(listOf(aDyingHero(), other))

        // When
        val actual = state.apply(damaged(HERO, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing one creature leaves another as it was`() {
        // Given
        val state = DndState(listOf(aDyingHero(successes = 1, failures = 1), aFoeWithEverythingToLose()))
        val expected = aFoeWithEverythingToLose()

        // When
        val actual = state.apply(DndEvent.Healed(HERO, 1)).actors.getValue(FOE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points for one creature leave another as it was`() {
        // Given
        val state = DndState(listOf(hero(), aFoeWithEverythingToLose()))
        val expected = aFoeWithEverythingToLose()

        // When
        val actual = state.apply(DndEvent.TempHpGained(HERO, 3)).actors.getValue(FOE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death saving throw by one creature leaves another as it was`() {
        // Given
        val state = DndState(listOf(aDyingHero(), aFoeWithEverythingToLose()))
        val expected = aFoeWithEverythingToLose()

        // When
        val actual = state.apply(DndEvent.DeathSaveRolled(HERO, face(15), 15)).actors.getValue(FOE)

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
        val actual = assertFailsWith<IllegalArgumentException> {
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

        // When
        val actual = DndState(listOf(foe(), hero()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `states with the same creatures hash alike whatever their order`() {
        // Given
        val expected = DndState(listOf(hero(), foe())).hashCode()

        // When
        val actual = DndState(listOf(foe(), hero())).hashCode()

        // Then
        assertEquals(expected, actual)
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
