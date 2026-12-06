package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer.Abilities.Cap
import com.yonatankarp.reroll.dnd.character.CharacterBuild.LevelEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterBuildTest {
    @Test
    fun `a level keeps its answers when the list it was given changes`() {
        // Given
        val given = mutableListOf<Answer>(skills(Arcana))
        val entry = LevelEntry(FIGHTER, given)
        val expected = 1

        // When
        given += skills(History)
        val actual = entry.answers.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skills answer keeps its skills when the set it was given changes`() {
        // Given
        val given = mutableSetOf(Arcana)
        val answer = Answer.Skills(given)
        val expected = setOf(Arcana)

        // When
        given += History
        val actual = answer.values

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an increase keeps its amounts when the map it was given changes`() {
        // Given
        val given = mutableMapOf(Strength to 1)
        val answer = Answer.Abilities(given, Cap.Twenty)
        val expected = mapOf(Strength to 1)

        // When
        given[Dexterity] = 2
        val actual = answer.increases

        // Then
        assertEquals(expected, actual)
    }
}
