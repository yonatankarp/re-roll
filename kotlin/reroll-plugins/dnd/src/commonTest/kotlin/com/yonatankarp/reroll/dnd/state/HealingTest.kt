package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HealingTest {
    @Test
    fun `healing a dying creature brings it back and clears its death saves`() {
        // Given
        val creature = aDyingHero(successes = 2, failures = 2)
        val expected = hero(hp = 3)

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a dying creature by nothing still clears its death saves`() {
        // Given
        val creature = aDyingHero(successes = 1, failures = 2)
        val expected = aDyingHero()

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a creature that is up clears its death saves`() {
        // Given
        val creature = hero(hp = 4, successes = 1, failures = 1)
        val expected = hero(hp = 6)

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing a stable creature brings it back`() {
        // Given
        val creature = aStableHero()
        val expected = hero(hp = 1)

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing an enemy at 0 brings it back`() {
        // Given
        val creature = foe(hp = 0, failures = 1)
        val expected = foe(hp = 4)

        // When
        val actual = creature.after(DndEvent.Healed(FOE, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing up to the largest hit points is kept`() {
        // Given
        val creature = hero(hp = Int.MAX_VALUE - 5)
        val expected = hero(hp = Int.MAX_VALUE)

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing past the largest hit points fails`() {
        // Given
        val creature = hero(hp = Int.MAX_VALUE - 5)
        val expected = "Hit Points can't go past ${Int.MAX_VALUE}"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { creature.after(DndEvent.Healed(HERO, 6)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing keeps the temporary hit points`() {
        // Given
        val creature = hero(hp = 4, tempHp = 3)
        val expected = hero(hp = 6, tempHp = 3)

        // When
        val actual = creature.after(DndEvent.Healed(HERO, 2))

        // Then
        assertEquals(expected, actual)
    }
}
