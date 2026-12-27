package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An item's +N, a shield's bonus to Armor Class or a magic item's bonus, is written one way: a whole number, at least 1.
class ItemPlusTest {
    private val file = "equipment/e.yaml"

    private fun aShieldOf(bonus: String) = "{ id: 'a:item/x', name: X, type: shield, bonus: $bonus }"

    private fun aRingOf(amount: String) = "{ id: 'a:item/x', name: X, type: magicItem, category: ring, rarity: rare, text: Shines., bonuses: [{ to: ac, amount: $amount }] }"

    @Test
    fun `a plus of no more than nothing is refused on a shield and on a magic item alike`() {
        // Given
        val rows = mapOf("a shield" to aShieldOf("0"), "a magic item" to aRingOf("0"))
        val expected = mapOf("a shield" to listOf("0.bonus: must be at least 1"), "a magic item" to listOf("0.bonuses.0.amount: must be at least 1"))

        // When
        val actual = rows.eachRead { toldOf(file, it) }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a plus of part of a number is refused on a shield and on a magic item alike`() {
        // Given
        val rows = mapOf("a shield" to aShieldOf("1.5"), "a magic item" to aRingOf("1.5"))
        val expected = mapOf("a shield" to 1, "a magic item" to 1)

        // When
        val actual = rows.eachRead { item -> toldOf(file, item).size }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `a shield with no plus is refused at its bonus`() {
        // Given
        val expected = true

        // When
        val actual = toldOf(file, "{ id: 'a:item/x', name: X, type: shield }").any { it.startsWith("0.bonus: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plus of 1 is read on a shield and on a magic item alike`() {
        // Given
        val rows = mapOf("a shield" to aShieldOf("1"), "a magic item" to aRingOf("1"))
        val expected = mapOf("a shield" to emptyList<String>(), "a magic item" to emptyList())

        // When
        val actual = rows.eachRead { toldOf(file, it) }

        // Then
        assertRows(expected, actual)
    }
}
