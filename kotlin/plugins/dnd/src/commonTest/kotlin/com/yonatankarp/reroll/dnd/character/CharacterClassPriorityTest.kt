package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import kotlin.test.Test
import kotlin.test.assertEquals

// The order a class wants its abilities high in: its primary abilities, the one it casts with, then the rest by what
// keeps a character alive.
class CharacterClassPriorityTest {
    @Test
    fun `a class casting with an ability that is not primary wants it right after its primary ones`() {
        // Given
        val characterClass = characterClass("test:class/strong-charismatic", primaryAbilities = listOf(Strength), spellcasting = Charisma)
        val expected = listOf(Strength, Charisma, Constitution, Dexterity, Wisdom, Intelligence)

        // When
        val actual = characterClass.priority

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with no primary ability wants the one it casts with first`() {
        // Given
        val characterClass = characterClass("test:class/intelligent-caster", spellcasting = Intelligence)
        val expected = listOf(Intelligence, Constitution, Dexterity, Wisdom, Charisma, Strength)

        // When
        val actual = characterClass.priority

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with two primary abilities and no spellcasting keeps their order`() {
        // Given
        val characterClass = characterClass("test:class/nimble-and-strong", primaryAbilities = listOf(Dexterity, Strength))
        val expected = listOf(Dexterity, Strength, Constitution, Wisdom, Charisma, Intelligence)

        // When
        val actual = characterClass.priority

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class casting with its primary ability names it once`() {
        // Given
        val characterClass = characterClass("test:class/wise-caster", primaryAbilities = listOf(Wisdom), spellcasting = Wisdom)
        val expected = listOf(Wisdom, Constitution, Dexterity, Charisma, Intelligence, Strength)

        // When
        val actual = characterClass.priority

        // Then
        assertEquals(expected, actual)
    }
}
