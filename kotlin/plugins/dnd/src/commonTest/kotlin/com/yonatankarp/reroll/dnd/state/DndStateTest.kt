package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class DndStateTest {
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
    fun `states whose creatures differ are not the same`() {
        // Given
        val expected = DndState(listOf(hero(hp = 9), foe()))

        // When
        val actual = DndState(listOf(foe(), hero()))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `events on one creature leave another as it was`() {
        // Given
        val other = foe(
            tempHp = 2, successes = 1, failures = 2, effects = listOf(conditionFrom(Condition.Prone, caster = HERO)),
            exhaustion = 1,
        )
        val state = DndState(listOf(hero(), other))
        val expected = other

        // When
        val actual = state.after(
            damaged(HERO, 4),
            DndEvent.Healed(HERO, 1),
            DndEvent.TempHpGained(HERO, 3),
            DndEvent.DeathSaveRolled(HERO, 15, 15),
            DndEvent.Stabilized(HERO),
        ).actors.getValue(FOE)

        // Then
        assertEquals(expected, actual)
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
