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
    fun `more temporary hit points than it has replace them and do not add`() {
        // Given
        val creature = hero(tempHp = 5)
        val expected = hero(tempHp = 8)

        // When
        val actual = creature.after(DndEvent.TempHpGained(HERO, 8))

        // Then
        assertEquals(expected, actual)
    }
}
