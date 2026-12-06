package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d7.ts (levelEntry's hit point gain at a first
// level and after one).
class CharacterClassTest {
    @Test
    fun aHitDieGivesItsMaximumAtTheFirstLevelAndHalfPlusOneAfter() {
        // Given
        val table = listOf(
            CharacterClass.HitDie.D6 to (6 to 4),
            CharacterClass.HitDie.D8 to (8 to 5),
            CharacterClass.HitDie.D10 to (10 to 6),
            CharacterClass.HitDie.D12 to (12 to 7),
        )
        val expected = table.map { (die, gains) -> die to gains }

        // When
        val actual = table.map { (die, _) -> die to (die.die.sides to die.fixedValue) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aClassWithNoLevelsCannotBe() {
        // Given
        val expected = "Class test:class/empty has no levels"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            characterClass("test:class/empty", levels = emptyMap())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aClassKeepsItsSavesAndLevelsAsTheyWereGiven() {
        // Given
        val saves = mutableSetOf(Ability.Strength)
        val levels = mutableMapOf(Level.of(1) to SpellSlots.None)
        val expected = Pair(setOf(Ability.Strength), mapOf(Level.of(1) to SpellSlots.None))

        // When
        val characterClass = characterClass(savingThrows = saves, levels = levels)
        saves += Ability.Wisdom
        levels[Level.of(2)] = SpellSlots.None
        val actual = Pair(characterClass.savingThrows, characterClass.levels)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun anIdPrintsAsItsContentId() {
        // Given
        val expected = "srd52:class/fighter"

        // When
        val actual = FIGHTER.id.toString()

        // Then
        assertEquals(expected, actual)
    }
}
