package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An Emanation moves with its origin unless it is stationary: Globe of Invulnerability's barrier is printed immobile,
// so its zone stays where it was cast, while Spirit Guardians' moves with its caster.
class ShippedZoneFollowsTest {
    @Test
    fun `only the zones that move with their caster follow it`() {
        // Given
        val rows = listOf("srd52:spell/globe-of-invulnerability", "srd52:spell/spirit-guardians")
        val expected = listOf(false, true)

        // When
        val actual = rows.map { "follows: true" in entryText("spells/core.yaml", it) }

        // Then
        assertEquals(expected, actual)
    }
}
