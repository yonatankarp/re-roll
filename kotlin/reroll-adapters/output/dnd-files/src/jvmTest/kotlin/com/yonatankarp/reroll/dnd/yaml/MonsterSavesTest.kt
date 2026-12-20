package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's saving throws are read, and each it prints adds its proficiency bonus: a:monster/x has Dexterity 14,
// Constitution 12 and proficiency 2.
class MonsterSavesTest {
    @Test
    fun `a save the stat block prints adds its proficiency and one it does not print adds none`() {
        // Given
        val expected = mapOf(Ability.Dexterity to 4, Ability.Constitution to 1)

        // When
        val monster = aMonsterWith("saves: [dex]").monster
        val actual = expected.keys.associateWith { monster?.saveModifier(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block that prints no saves adds no proficiency to any`() {
        // Given
        val expected = mapOf(Ability.Dexterity to 2, Ability.Constitution to 1)

        // When
        val monster = aMonsterWith().monster
        val actual = expected.keys.associateWith { monster?.saveModifier(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of an ability the rules do not know is refused`() {
        // Given
        val expected = listOf("0.saves.0: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = toldOfAMonsterWith("saves: [luck]")

        // Then
        assertEquals(expected, actual)
    }
}
