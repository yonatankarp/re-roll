package com.yonatankarp.reroll.ui.creation

import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlin.test.Test
import kotlin.test.assertEquals

// Which steps of the goblin ambush make a hero: those with ways in or a hero being made, never a new level's picks.
class MakesAHeroTest {
    @Test
    fun `every recorded step of making a hero makes one`() {
        // Given
        val steps = listOf(
            "creation-ways-in", "creation-species", "creation-class", "creation-background", "creation-abilities",
            "creation-skills", "creation-name", "creation-review",
        )
        val expected = steps.map { it to true }

        // When
        val actual = steps.map { it to RecordedView.of(it).creation.makesAHero }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new level's picks, with no way in and no hero shown, make no hero`() {
        // Given
        val steps = listOf("level-up-skill", "level-up-spell")
        val expected = steps.map { it to false }

        // When
        val actual = steps.map { it to RecordedView.of(it).creation.makesAHero }

        // Then
        assertEquals(expected, actual)
    }
}
