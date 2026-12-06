package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageTypeTest {
    @Test
    fun `there are thirteen types of damage`() {
        // Given
        val expected = listOf(
            "Acid", "Bludgeoning", "Cold", "Fire", "Force", "Lightning", "Necrotic", "Piercing", "Poison", "Psychic",
            "Radiant", "Slashing", "Thunder",
        )

        // When
        val actual = DamageType.entries.map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
