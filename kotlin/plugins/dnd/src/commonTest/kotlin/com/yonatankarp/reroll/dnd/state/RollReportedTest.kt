package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A roll reported for the log changes nothing, and names a face of the d20.

class RollReportedTest {
    @Test
    fun `a roll reported leaves the state as it was, its gold and difficulty too`() {
        // Given
        val expected = DndState(listOf(hero(), foe()), Coins.of(250), Difficulty.Hard)

        // When
        val actual = expected.after(DndEvent.RollReported(HERO, 9, 12, Dc.of(12)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll reported for a creature not in the state still changes nothing`() {
        // Given
        val expected = DndState(listOf(hero()))

        // When
        val actual = expected.after(DndEvent.RollReported(ActorId("stranger"), 9, 12, Dc.of(12)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll is reported with any face of the d20`() {
        // Given
        val expected = (1..20).toList()

        // When
        val actual = expected.map { DndEvent.RollReported(HERO, it, it, Dc.of(1)).natural }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll can't be reported with a natural 0`() {
        // Given
        val expected = "A d20 shows 1 to 20, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.RollReported(HERO, 0, 0, Dc.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll can't be reported with a natural 21`() {
        // Given
        val expected = "A d20 shows 1 to 20, not 21"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.RollReported(HERO, 21, 21, Dc.of(1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll succeeds at its DC and above`() {
        // Given
        val totals = listOf(Int.MIN_VALUE, 11, 12, 13)
        val expected = listOf(false, false, true, true)

        // When
        val actual = totals.map { DndEvent.RollReported(HERO, 9, it, Dc.of(12)).success }

        // Then
        assertEquals(expected, actual)
    }
}
