package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals

class TemporaryHitPointsTest {
    @Test
    fun `fewer temporary hit points than it has leave the larger`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 5)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as many temporary hit points as it has are not added`() {
        // Given
        val creature = hero(tempHp = 8)
        val expected = hero(tempHp = 8)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `more temporary hit points than it has replace them and do not add`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 8)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature with none gains temporary hit points`() {
        // Given
        val creature = hero()
        val expected = hero(tempHp = 5)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying creature gains temporary hit points and stays dying`() {
        // Given
        val creature = aDyingHero(failures = 1)
        val expected = aDyingHero(failures = 1, tempHp = 5)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 5))

        // Then
        assertEquals(expected, actual)
    }
}
