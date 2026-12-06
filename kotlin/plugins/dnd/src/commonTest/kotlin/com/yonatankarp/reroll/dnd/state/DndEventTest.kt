package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DndEventTest {
    @Test
    fun `damage is never below 0`() {
        // Given
        val expected = "Damage can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { damaged(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no damage and the largest there is are damage`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { damaged(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing is never below 0`() {
        // Given
        val expected = "Healing can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.Healed(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no healing and the largest there is are healing`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { DndEvent.Healed(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points gained are never below 0`() {
        // Given
        val expected = "Temporary Hit Points can't be -1"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.TempHpGained(HERO, -1) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no temporary hit points and the largest there are are gained`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table

        // When
        val actual = table.map { DndEvent.TempHpGained(HERO, it).amount }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save counts as a face of the d20`() {
        // Given
        val table = listOf(1, 20)
        val expected = table

        // When
        val actual = table.map { DndEvent.DeathSaveRolled(HERO, counts = it, total = it).counts }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a death save cannot count as what no d20 shows`() {
        // Given
        val table = listOf(
            0 to "A d20 counts as 1 to 20, not 0",
            21 to "A d20 counts as 1 to 20, not 21",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (counts, _) ->
            assertFailsWith<IllegalArgumentException> { DndEvent.DeathSaveRolled(HERO, counts, total = 10) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
