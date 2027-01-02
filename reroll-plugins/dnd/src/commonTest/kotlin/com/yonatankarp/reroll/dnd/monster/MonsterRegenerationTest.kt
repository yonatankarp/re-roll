package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stat block's Regeneration regains at least 1 Hit Point, and keeps the types of damage that stop it as they were
// when it was made.

class MonsterRegenerationTest {
    @Test
    fun `regeneration of no hit points cannot be made`() {
        // Given
        val expected = "Regeneration regains at least 1 Hit Point, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Monster.Regeneration(0, emptySet()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `regeneration keeps what stops it when the types it was made with change`() {
        // Given
        val stops = mutableSetOf(DamageType.Acid, DamageType.Fire)
        val regeneration = Monster.Regeneration(15, stops)
        val expected = setOf(DamageType.Acid, DamageType.Fire)

        // When
        stops.clear()
        val actual = regeneration.stoppedBy

        // Then
        assertEquals(expected, actual)
    }
}
