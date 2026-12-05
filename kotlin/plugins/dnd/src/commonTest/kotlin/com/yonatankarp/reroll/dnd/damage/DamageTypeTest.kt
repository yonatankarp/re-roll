package com.yonatankarp.reroll.dnd.damage

import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d3.ts (DAMAGE_TYPES).
class DamageTypeTest {
    @Test
    fun thereAreThirteenTypesOfDamage() {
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
