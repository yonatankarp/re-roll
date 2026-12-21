package com.yonatankarp.reroll.dnd.equipment

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ArmorTest {
    @Test
    fun `armour giving no armor class cannot be built`() {
        // Given
        val table = listOf(
            0 to "Armour gives an Armor Class of at least 1, not 0",
            -1 to "Armour gives an Armor Class of at least 1, not -1",
            Int.MIN_VALUE to "Armour gives an Armor Class of at least 1, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (base, _) ->
            assertFailsWith<IllegalArgumentException> {
                Armor(Armor.Type.Light, base, Armor.Dexterity.Added, hampersStealth = false, strength = null)
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dexterity cap below zero cannot be built`() {
        // Given
        val table = listOf(
            -1 to "Armour lets in a Dexterity modifier of at least 0, not -1",
            Int.MIN_VALUE to "Armour lets in a Dexterity modifier of at least 0, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (max, _) ->
            assertFailsWith<IllegalArgumentException> { Armor.Dexterity.AddedUpTo(max) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shield adding nothing cannot be built`() {
        // Given
        val table = listOf(
            0 to "A shield adds at least 1 to Armor Class, not 0",
            -1 to "A shield adds at least 1 to Armor Class, not -1",
            Int.MIN_VALUE to "A shield adds at least 1 to Armor Class, not -2147483648",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (bonus, _) -> assertFailsWith<IllegalArgumentException> { Shield(bonus) }.message }

        // Then
        assertEquals(expected, actual)
    }
}
