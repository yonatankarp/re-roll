package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Grappler's prerequisite as the SRD prints it: Level 4+, Strength or Dexterity 13+.
private val GRAPPLERS = Feat.Prerequisite.Checked(Level.of(4), Feat.Prerequisite.Minimum(setOf(Strength, Dexterity), Ability.Score.of(13)), false)

// Boon of Spell Recall's: Level 19+, the Spellcasting feature.
private val SPELL_RECALLS = Feat.Prerequisite.Checked(Level.of(19), null, true)

// Who may take a feat by its prerequisite: the character level, a least score in any one of some abilities, and casting
// spells, each checked where written; a prerequisite with a part the rules can't check is met by no one.
class FeatPrerequisiteTest {
    @Test
    fun `grappler is met from level 4 by strength or dexterity of 13 and not by 12 in both`() {
        // Given
        val table = listOf(
            Triple(4, abilityScores(strength = 13, dexterity = 10), true),
            Triple(4, abilityScores(strength = 10, dexterity = 13), true),
            Triple(4, abilityScores(strength = 12, dexterity = 12), false),
            Triple(3, abilityScores(strength = 13, dexterity = 13), false),
            Triple(20, abilityScores(strength = 8, dexterity = 30), true),
        )
        val expected = table.map { it.third }

        // When
        val actual = table.map { (level, scores, _) -> GRAPPLERS.metBy(Level.of(level), scores, casts = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a score in an ability the prerequisite does not name does not meet it`() {
        // Given
        val expected = false

        // When
        val actual = GRAPPLERS.metBy(Level.of(4), abilityScores(constitution = 18), casts = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spell recall needs both level 19 and casting spells`() {
        // Given
        val table = listOf(
            (19 to true) to true,
            (19 to false) to false,
            (18 to true) to false,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (asked, _) -> SPELL_RECALLS.metBy(Level.of(asked.first), abilityScores(), asked.second) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no prerequisite is met at level 1 with the lowest scores and no spells`() {
        // Given
        val expected = true

        // When
        val actual = Feat.Prerequisite.NONE.metBy(Level.of(1), abilityScores(1, 1, 1, 1, 1, 1), casts = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prerequisite the rules cannot check is not met even at level 20 with every score 30 and spells`() {
        // Given
        val expected = false

        // When
        val actual = Feat.Prerequisite.Unchecked.metBy(Level.of(20), abilityScores(30, 30, 30, 30, 30, 30), casts = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a least score names at least one ability`() {
        // Given
        val expected = "A minimum score names at least one ability"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Feat.Prerequisite.Minimum(emptySet(), Ability.Score.of(13)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
