package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.gold
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun spent(gold: Coins) = listOf(Occurrence.Own(DndEvent.GoldSpent(gold)))

class PurseTest {
    @Test
    fun `a price the party can pay is paid in full`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withGold(gold(10))
        val expected = spent(gold(3))

        // When
        val actual = run.applying(DndEffect.SpendGold(gold(3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a price past the purse takes all there is, to the copper`() {
        // Given: each purse in copper, the price in gold pieces, and what the party pays
        val table = listOf(Triple(200, 3, 200), Triple(50, 3, 50), Triple(1234, 13, 1234))
        val expected = table.map { (_, _, paid) -> spent(Coins.of(paid)) }

        // When
        val actual = table.map { (purse, price, _) ->
            aRunAs(SRD_FIGHTER).withGold(Coins.of(purse)).applying(DndEffect.SpendGold(gold(price))).events
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty purse pays nothing`() {
        // Given
        val run = aRunAs(SRD_FIGHTER)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = run.applying(DndEffect.SpendGold(gold(3))).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a price of nothing is refused`() {
        // Given
        val expected = "A price is more than nothing"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEffect.SpendGold(Coins.None) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party has the gold when its purse holds at least that much`() {
        // Given: each purse in copper and the gold asked, and whether the party has it
        val table = listOf(
            Triple(1000, 10, true),
            Triple(999, 10, false),
            Triple(1001, 10, true),
            Triple(0, 1, false),
            Triple(100, 1, true),
        )
        val expected = table.map { (_, _, has) -> has }

        // When
        val actual = table.map { (purse, asked, _) ->
            THE_RULES.holds(DndPredicate.HasGold(gold(asked)), aRunAs(SRD_FIGHTER).withGold(Coins.of(purse)))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking whether the party has nothing is refused`() {
        // Given
        val expected = "A price is more than nothing"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndPredicate.HasGold(Coins.None) }.message

        // Then
        assertEquals(expected, actual)
    }
}
