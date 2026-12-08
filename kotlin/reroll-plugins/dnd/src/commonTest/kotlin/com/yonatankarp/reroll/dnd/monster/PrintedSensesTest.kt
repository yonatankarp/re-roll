package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.creature.Senses
import kotlin.test.Test
import kotlin.test.assertEquals

// The senses a stat block prints in its text, as "Senses Darkvision 60 ft.; Passive Perception 9".

class PrintedSensesTest {
    @Test
    fun `a stat block with no text has no senses`() {
        // Given
        val expected = Senses.NONE

        // When
        val actual = SrdMonsters.goblinWarrior.senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing darkvision sees 60 feet in the dark`() {
        // Given
        val expected = Senses(60, 0, 0)

        // When
        val actual = SrdMonsters.goblinWarriorPrinting("Senses Darkvision 60 ft.; Passive Perception 9").senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing blindsight has it`() {
        // Given
        val expected = Senses(0, 10, 0)

        // When
        val actual = SrdMonsters.goblinWarriorPrinting("Senses Blindsight 10 ft.; Passive Perception 9").senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block printing truesight has it`() {
        // Given
        val expected = Senses(0, 0, 120)

        // When
        val actual = SrdMonsters.goblinWarriorPrinting("Senses Truesight 120 ft.; Passive Perception 19").senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sense printed twice reaches the farther, in any case`() {
        // Given
        val text = "Senses darkvision 30 ft., Blindsight 10 ft., Darkvision 90 ft.; Passive Perception 9"
        val expected = Senses(90, 10, 0)

        // When
        val actual = SrdMonsters.goblinWarriorPrinting(text).senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sense printed twice reaches the farther when that comes first`() {
        // Given
        val text = "Senses Truesight 60 ft., Truesight 20 ft.; Passive Perception 9"
        val expected = Senses(0, 0, 60)

        // When
        val actual = SrdMonsters.goblinWarriorPrinting(text).senses()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text naming no sense in feet has none`() {
        // Given
        val text = "Actions Multiattack. The goblin makes two Scimitar attacks. Its darkvision is keen."
        val expected = Senses.NONE

        // When
        val actual = SrdMonsters.goblinWarriorPrinting(text).senses()

        // Then
        assertEquals(expected, actual)
    }
}
