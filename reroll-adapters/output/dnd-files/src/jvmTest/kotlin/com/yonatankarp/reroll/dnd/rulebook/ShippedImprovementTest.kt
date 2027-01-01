package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped classes' Ability Score Improvement asks a general feat at the levels their tables print it, of the
// shipped general feats: Ability Score Improvement, two increases of any ability and repeatable, and Grappler, one of
// Strength or Dexterity.
class ShippedImprovementTest {
    private fun shipped(name: String) = goblinAmbushRulebook.everyClass.single { it.id.content.toString() == "srd52:class/$name" }

    // The levels at which [name] asks a general feat.
    private fun improvingLevels(name: String): List<Int> = (1..20).filter { level ->
        shipped(name).choicesAt(Level.of(level)).any { it is CharacterClass.Choice.GeneralFeat }
    }

    // The general feats the fighter's fourth level offers, each by its id, what it raises, how often and whether again.
    private fun Feat.read() = listOf(id.toString(), abilityIncrease, increases, repeatable)

    @Test
    fun `the fighter asks a general feat at levels 4, 6, 8, 12, 14 and 16`() {
        // Given
        val expected = listOf(4, 6, 8, 12, 14, 16)

        // When
        val actual = improvingLevels("fighter")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue asks a general feat at levels 4, 8, 10, 12 and 16`() {
        // Given
        val expected = listOf(4, 8, 10, 12, 16)

        // When
        val actual = improvingLevels("rogue")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's feat is ability score improvement, any ability twice and again, or grappler, strength or dexterity once`() {
        // Given
        val expected = listOf(
            listOf("srd52:feat/ability-score-improvement", Ability.entries.toSet(), 2, true),
            listOf("srd52:feat/grappler", setOf(Ability.Strength, Ability.Dexterity), 1, false),
        )

        // When
        val actual = shipped("fighter").choicesAt(Level.of(4)).filterIsInstance<CharacterClass.Choice.GeneralFeat>().single()
            .feats.map { it.read() }

        // Then
        assertEquals(expected, actual)
    }
}
