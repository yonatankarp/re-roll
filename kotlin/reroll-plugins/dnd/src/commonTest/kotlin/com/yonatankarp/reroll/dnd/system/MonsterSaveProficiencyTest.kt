package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block adds its proficiency bonus to each saving throw it prints: a goblin warrior made up proficient in
// Dexterity saves (Dexterity +2, Constitution +0, proficiency +2), on the faces given.

private fun aDexteritySavingGoblin(exhaustion: Int = 0) =
    aGoblin(exhaustion = exhaustion, statBlock = testMonster("dexterity-saving"))

class MonsterSaveProficiencyTest {
    @Test
    fun `a stat block adds its proficiency to a save it prints`() {
        // Given
        val expected = Saved(true, aSave(GOBLIN, Ability.Dexterity, 14, 10, 14), listOf(10))

        // When
        val actual = saving(aDexteritySavingGoblin(), Ability.Dexterity, 14, 10, rulebook = ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block adds no proficiency to a save it does not print`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Constitution, 11, 10, 10), listOf(10))

        // When
        val actual = saving(aDexteritySavingGoblin(), Ability.Constitution, 11, 10, rulebook = ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two levels of exhaustion take 4 off a save the stat block prints`() {
        // Given
        val expected = Saved(false, aSave(GOBLIN, Ability.Dexterity, 11, 10, 10), listOf(10))

        // When
        val actual = saving(aDexteritySavingGoblin(exhaustion = 2), Ability.Dexterity, 11, 10, rulebook = ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
