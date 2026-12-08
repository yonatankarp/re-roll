package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.ALERT
import kotlin.test.Test
import kotlin.test.assertEquals

// A character's Initiative: its Dexterity modifier, and its proficiency bonus with Alert, whether answered or given by
// its background.

class CharacterInitiativeTest {
    @Test
    fun `the fighter adds dexterity 13 and alert answered`() {
        // Given
        val expected = 3

        // When
        val actual = fighterPregen(1).built().initiative

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue adds dexterity 17 and alert from its criminal background`() {
        // Given
        val expected = 5

        // When
        val actual = roguePregen(1).built().initiative

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `alert from the background and answered again counts once`() {
        // Given: a Criminal of Dexterity 10 who answers Alert too
        val expected = 2

        // When
        val build = buildOf(abilityScores(), CRIMINAL, emptyMap(), listOf(level(FIGHTER, feats(ALERT))))
        val actual = build.built().initiative

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character with no alert has its dexterity modifier alone`() {
        // Given: a Soldier of Dexterity 8
        val expected = -1

        // When
        val build = buildOf(abilityScores(dexterity = 8), SOLDIER, emptyMap(), listOf(level(FIGHTER)))
        val actual = build.built().initiative

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `alert adds the proficiency bonus of the character's level`() {
        // Given: a Criminal of Dexterity 10 at level 5
        val expected = 3

        // When
        val actual = buildOf(abilityScores(), CRIMINAL, emptyMap(), levels(FIGHTER, 5)).built().initiative

        // Then
        assertEquals(expected, actual)
    }
}
