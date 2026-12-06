package com.yonatankarp.reroll.dnd.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DndEventTest {
    @Test
    fun anAmountIsNeverBelowZero() {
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
    fun noAmountAndTheLargestAreAmounts() {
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
}
