package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush played from seed u8a, as its views were recorded: what the decision waited on asks at each of the
// rule system's moments the page draws its prompt for, and the scene's own decision, which asks the scene's words. The
// level's spell is the first of the two the wizard's book learns at level 2 here, where the recording asked one, and is
// asked so (#312 W1).
class RecordedPromptsTest {
    @Test
    fun `the scene's own decision asks what the scene reads as, so the page draws no prompt over its choices`() {
        // Given
        val road = u8a.waitingOn("scene:road")
        val expected = road.scene

        // When
        val actual = road.pending?.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the skill and the spell the new level asks for are asked as recorded`() {
        // Given
        val expected = listOf(recordedView("level-up-skill"), recordedView("level-up-spell")).map { it.at("decision").at("prompt") }
            .map { if (it == ONE_SPELL) FIRST_OF_TWO_SPELLS else it }

        // When
        val actual = listOf(u8a.offering("arcana", "history", "investigation"), u8a.first { it.pending?.id.orEmpty().endsWith(":spells-0") })
            .map { it.pending?.prompt }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the short rest asks as recorded, with the hero's hit points and hit dice`() {
        // Given
        val expected = recordedView("short-rest").at("decision").at("prompt")

        // When
        val actual = u8a.waitingOn("dnd5.5e:shortRest").pending?.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `changing gear asks as recorded, with the items the hero is attuned to`() {
        // Given
        val expected = recordedView("sheet-changing-gear").at("decision").at("prompt")

        // When
        val actual = u8a.waitingOn("dnd5.5e:gear").pending?.prompt

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val ONE_SPELL = "Choose a spell."
        const val FIRST_OF_TWO_SPELLS = "Choose a spell (1 of 2)."
    }
}
