package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped species' traits that start past character level 1, as the SRD prints them, put together for a run of the
// goblin ambush.
class ShippedTraitLevelsTest {
    @Test
    fun `only draconic flight and large form start later and both at character level 5`() {
        // Given
        val expected = mapOf("dragonborn-draconic-flight" to Level.of(5), "goliath-large-form" to Level.of(5))

        // When
        val actual = goblinAmbushRulebook.species.flatMap { it.traits }.filter { it.starts != Level.of(1) }
            .associate { it.id.content.name to it.starts }

        // Then
        assertEquals(expected, actual)
    }
}
