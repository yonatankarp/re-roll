package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DndEventTest {
    @Test
    fun `an amount of damage healing or temporary hit points is never below zero`() {
        // Given
        val table = listOf<Pair<() -> DndEvent, String>>(
            { damaged(HERO, -1) } to "Damage can't be -1",
            { damaged(HERO, Int.MIN_VALUE, critical = true, massive = true) } to "Damage can't be ${Int.MIN_VALUE}",
            { DndEvent.Healed(HERO, -1) } to "Healing can't be -1",
            { DndEvent.Healed(HERO, Int.MIN_VALUE) } to "Healing can't be ${Int.MIN_VALUE}",
            { DndEvent.TempHpGained(HERO, -1) } to "Temporary Hit Points can't be -1",
            { DndEvent.TempHpGained(HERO, Int.MIN_VALUE) } to "Temporary Hit Points can't be ${Int.MIN_VALUE}",
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (event, _) -> assertFailsWith<IllegalArgumentException> { event() }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no amount and the largest are amounts`() {
        // Given
        val table = listOf(0, Int.MAX_VALUE)
        val expected = table.map { listOf(it, it, it) }

        // When
        val actual = table.map { amount ->
            listOf(
                damaged(HERO, amount).amount,
                DndEvent.Healed(HERO, amount).amount,
                DndEvent.TempHpGained(HERO, amount).amount,
            )
        }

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
            Int.MIN_VALUE to "A d20 counts as 1 to 20, not ${Int.MIN_VALUE}",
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
