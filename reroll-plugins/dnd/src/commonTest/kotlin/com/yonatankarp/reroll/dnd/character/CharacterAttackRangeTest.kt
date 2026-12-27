package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import kotlin.test.Test
import kotlin.test.assertEquals

// How far a character's attacks reach, in feet, with the start of a long range where there is one: a weapon's reach
// or range, a thrown weapon's range, and a spell's range.

private fun reachOf(character: Character, id: KnownAction.Id) =
    actionOf(character, id).attack.range.let { it.feet to it.normal }

class CharacterAttackRangeTest {
    @Test
    fun `a longsword reaches 5 feet`() {
        // Given
        val expected = 5 to null

        // When
        val actual = reachOf(theFighter(), swing("longsword"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shortbow shoots out to 320 feet, past 80 with disadvantage`() {
        // Given
        val expected = 320 to 80

        // When
        val actual = reachOf(theFighter(), swing("shortbow"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown flies out to 60 feet, past 20 with disadvantage`() {
        // Given
        val expected = 60 to 20

        // When
        val actual = reachOf(theWizard(), throwOf("dagger"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike reaches 5 feet`() {
        // Given
        val expected = 5 to null

        // When
        val actual = reachOf(theWizard(), KnownAction.Id.UnarmedStrike)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire bolt reaches 120 feet and ray of frost 60, neither with a long range`() {
        // Given
        val expected = listOf(120 to null, 60 to null)

        // When
        val actual = listOf(FIRE_BOLT, RAY_OF_FROST).map { reachOf(theWizard(), KnownAction.Id.Cast(it.id)) }

        // Then
        assertEquals(expected, actual)
    }
}
