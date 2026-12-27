package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.History
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackgroundTest {
    @Test
    fun `a background lists three abilities or all six`() {
        // Given
        val table = listOf(
            setOf(Strength, Dexterity) to "A background lists three abilities or all six, not 2",
            setOf(Strength, Dexterity, Constitution, Charisma) to "A background lists three abilities or all six, not 4",
            setOf(Strength, Dexterity, Constitution, Charisma, Wisdom) to "A background lists three abilities or all six, not 5",
        )
        val expected = table.map { (_, message) -> message }

        // When
        val actual = table.map { (abilities, _) ->
            assertFailsWith<IllegalArgumentException> { Background(srdBackground("sage"), abilities, setOf(Athletics), null) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's background whose increase goes to any ability lists all six`() {
        // Given
        val expected = Ability.entries.toSet()

        // When
        val actual = Background(srdBackground("wanderer"), Ability.entries.toSet(), setOf(Athletics), null).abilities

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background gives at most two skills`() {
        // Given
        val expected = "A background gives at most two skills, not 3"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Background(srdBackground("sage"), setOf(Strength, Dexterity, Constitution), setOf(Athletics, Arcana, History), null)
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background may give no skill or two`() {
        // Given
        val abilities = setOf(Strength, Dexterity, Constitution)
        val table = listOf(emptySet(), setOf(Athletics), setOf(Athletics, Arcana))
        val expected = table

        // When
        val actual = table.map { Background(srdBackground("sage"), abilities, it, null).skills }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background keeps its abilities and skills as they were given`() {
        // Given
        val abilities = mutableSetOf(Strength, Dexterity, Constitution)
        val skills = mutableSetOf(Athletics)
        val expected = Pair(setOf(Strength, Dexterity, Constitution), setOf(Athletics))

        // When
        val background = Background(srdBackground("sage"), abilities, skills, null)
        abilities += Charisma
        skills += History
        val actual = Pair(background.abilities, background.skills)

        // Then
        assertEquals(expected, actual)
    }
}
