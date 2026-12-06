package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.History
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackgroundTest {
    @Test
    fun aBackgroundListsThreeAbilities() {
        // Given
        val table = listOf(
            setOf(Strength, Dexterity) to "A background lists three abilities, not 2",
            setOf(Strength, Dexterity, Constitution, Charisma) to "A background lists three abilities, not 4",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (abilities, _) ->
            assertFailsWith<IllegalArgumentException> { Background(abilities, setOf(Athletics)) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aBackgroundGivesAtMostTwoSkills() {
        // Given
        val expected = "A background gives at most two skills, not 3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Background(setOf(Strength, Dexterity, Constitution), setOf(Athletics, Arcana, History))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aBackgroundMayGiveNoSkillOrTwo() {
        // Given
        val abilities = setOf(Strength, Dexterity, Constitution)
        val table = listOf(emptySet(), setOf(Athletics), setOf(Athletics, Arcana))
        val expected = table

        // When
        val actual = table.map { Background(abilities, it).skills }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aBackgroundKeepsItsAbilitiesAndSkillsAsTheyWereGiven() {
        // Given
        val abilities = mutableSetOf(Strength, Dexterity, Constitution)
        val skills = mutableSetOf(Athletics)
        val expected = Pair(setOf(Strength, Dexterity, Constitution), setOf(Athletics))

        // When
        val background = Background(abilities, skills)
        abilities += Charisma
        skills += History
        val actual = Pair(background.abilities, background.skills)

        // Then
        assertEquals(expected, actual)
    }
}
