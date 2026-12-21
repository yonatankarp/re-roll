package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// Skills read from a book's table of them.
class SkillRowsTest {
    private fun section(vararg rows: String) = (listOf("Some text before.", "") + rows + listOf("", "After.")).joinToString("\n")

    // The header and the rule under it left out; a name of several words made a dashed id; spaces round cells taken off.
    @Test
    fun `each row of a table of skills is a skill with its other cells as its text`() {
        // Given
        val body = section(
            "| Skill | Ability | Example |", "| --- | --- | --- |", "| Acrobatics | Dexterity | Stay on your feet. |",
            "|  Animal Handling | Wisdom | Calm a beast |", "| Sleight of Hand | Dexterity | Palm a coin |",
        )
        val expected = listOf(
            SkillRow("acrobatics", "Acrobatics", "Dexterity: Stay on your feet."),
            SkillRow("animal-handling", "Animal Handling", "Wisdom: Calm a beast"),
            SkillRow("sleight-of-hand", "Sleight of Hand", "Dexterity: Palm a coin"),
        )

        // When
        val actual = skillRows(body)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an aligned rule is a rule too`() {
        // Given
        val expected = listOf(SkillRow("stealth", "Stealth", "Dexterity"))

        // When
        val actual = skillRows(section("| Skill | Ability |", "|:---|---:|", "| Stealth | Dexterity |"))

        // Then
        assertEquals(expected, actual)
    }

    // A row that is no skill, a row with nothing to say, no rows and no table.
    @Test
    fun `a table that is not all skills with something to say is none`() {
        // Given
        val expected = listOf(emptyList<SkillRow>(), emptyList(), emptyList(), emptyList())

        // When
        val actual = listOf(
            skillRows(section("| Skill | Ability |", "| --- | --- |", "| Stealth | Dexterity |", "| Juggling | Dexterity |")),
            skillRows(section("| Skill | Ability |", "| --- | --- |", "| Stealth |  |")),
            skillRows(section("| Skill | Ability |", "| --- | --- |")),
            skillRows("Just prose."),
        )

        // Then
        assertEquals(expected, actual)
    }
}
