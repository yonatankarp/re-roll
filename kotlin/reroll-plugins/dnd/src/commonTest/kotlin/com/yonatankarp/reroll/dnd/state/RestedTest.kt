package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val STILL_SPENT = spent(SECOND_WIND to 1)

class RestedTest {
    @Test
    fun `a short rest leaves spent only what it did not give back, and nothing else`() {
        // Given
        val creature = hero(hp = 3, tempHp = 4, exhaustion = 2, spent = spent(HIT_DICE to 1, SECOND_WIND to 1))
        val expected = hero(hp = 3, tempHp = 4, exhaustion = 2, spent = STILL_SPENT)

        // When
        val actual = creature.after(DndEvent.Rested(HERO, Rest.Short, 12, STILL_SPENT, 0, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest heals to the maximum, clears temporary hit points, and takes a level of Exhaustion`() {
        // Given
        val creature = hero(hp = 3, tempHp = 4, exhaustion = 2, spent = spent(HIT_DICE to 1, SECOND_WIND to 1))
        val expected = hero(hp = 12, tempHp = 0, exhaustion = 1, spent = STILL_SPENT)

        // When
        val actual = creature.after(DndEvent.Rested(HERO, Rest.Long, 12, STILL_SPENT, 0, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest a disease hampers keeps the hit points lost and the Exhaustion, and still clears temporary hit points`() {
        // Given
        val creature = hero(hp = 3, tempHp = 4, exhaustion = 2, spent = spent(HIT_DICE to 1, SECOND_WIND to 1))
        val expected = hero(hp = 3, tempHp = 0, exhaustion = 2, spent = STILL_SPENT)

        // When
        val actual = creature.after(DndEvent.Rested(HERO, Rest.Long, 12, STILL_SPENT, 0, 0, keepHp = true, keepExhaustion = true))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gets a dying creature up with its death saving throws cleared`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 1)
        val expected = hero(hp = 12)

        // When
        val actual = creature.after(DndEvent.Rested(HERO, Rest.Long, 12, Actor.Spent.Nothing, 0, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest at no Exhaustion leaves none`() {
        // Given
        val creature = hero(hp = 3)
        val expected = Actor.Exhaustion.of(0)

        // When
        val actual = creature.after(DndEvent.Rested(HERO, Rest.Long, 12, Actor.Spent.Nothing, 0, 0)).exhaustion

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with no hit points at most is refused`() {
        // Given
        val expected = "A creature has 1 or more Hit Points at most, not 0"

        // When
        val actual =
            assertFailsWith<IllegalArgumentException> { DndEvent.Rested(HERO, Rest.Long, 0, Actor.Spent.Nothing, 0, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest of no hours is refused`() {
        // Given
        val expected = "A rest lasts an hour or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.RestFinished(Rest.Short, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest healing or spending less than nothing is refused`() {
        // Given
        val expected = listOf("A rest heals 0 or more Hit Points, not -1", "A rest spends 0 or more Hit Dice, not -1")

        // When
        val actual = listOf(
            assertFailsWith<IllegalArgumentException> { DndEvent.Rested(HERO, Rest.Short, 12, Actor.Spent.Nothing, -1, 0) }.message,
            assertFailsWith<IllegalArgumentException> { DndEvent.Rested(HERO, Rest.Short, 12, Actor.Spent.Nothing, 0, -1) }.message,
        )

        // Then
        assertEquals(expected, actual)
    }
}
