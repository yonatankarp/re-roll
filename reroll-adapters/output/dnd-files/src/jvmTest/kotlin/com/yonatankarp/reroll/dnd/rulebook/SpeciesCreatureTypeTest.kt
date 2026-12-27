package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import kotlin.test.Test
import kotlin.test.assertEquals

// A species a book writes of a creature type other than Humanoid makes its heroes of that type.
class SpeciesCreatureTypeTest {
    @Test
    fun `a species of another creature type is of that type in the rulebook`() {
        // Given
        val expected = CreatureType.Construct

        // When
        val rulebook = rulebookWith(
            mapOf("species/s.yaml" to "- { id: 'a:species/x', name: X, text: T, size: medium, creatureType: Construct, speed: 30 }\n"),
        )
        val actual = rulebook.species.single { it.id == id("a:species/x") }.creatureType

        // Then
        assertEquals(expected, actual)
    }
}
