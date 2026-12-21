package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.classId
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A class's choice of skills or of Expertise keeps the id its class writes, which the level's question is told apart by:
// the wizard's Scholar, the ranger's Deft Explorer, the barbarian's Primal Knowledge, and a plain choice of skills.
class ShippedChoiceIdsTest {
    private fun idsAt(characterClass: String, level: Int): List<String> =
        requireNotNull(goblinAmbushRulebook.characterClass(classId("srd52:class/$characterClass"))).choicesAt(Level.of(level))
            .mapNotNull { (it as? CharacterClass.Choice.Skills)?.id ?: (it as? CharacterClass.Choice.Expertise)?.id }

    @Test
    fun `each class's choices of skills and expertise keep their written ids`() {
        // Given
        val asked = listOf("wizard" to 2, "ranger" to 2, "barbarian" to 3, "fighter" to 1)
        val expected = listOf(listOf("scholar"), listOf("deft-explorer"), listOf("primal-knowledge"), listOf("skills"))

        // When
        val actual = asked.map { (characterClass, level) -> idsAt(characterClass, level) }

        // Then
        assertEquals(expected, actual)
    }
}
