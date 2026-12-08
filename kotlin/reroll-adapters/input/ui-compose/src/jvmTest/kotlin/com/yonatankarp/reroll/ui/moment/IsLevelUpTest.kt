package com.yonatankarp.reroll.ui.moment

import com.yonatankarp.reroll.ui.fixtures.RecordedView
import kotlin.test.Test
import kotlin.test.assertEquals

class IsLevelUpTest {
    @Test
    fun `of every step recorded only the level's choices are drawn as plain picks`() {
        // Given: the ways in have doors and no hero, each step of the build a hero and no doors, a level's choice neither.
        val steps = mapOf(
            "creation-ways-in" to false,
            "creation-species" to false,
            "creation-class" to false,
            "creation-background" to false,
            "creation-abilities" to false,
            "creation-skills" to false,
            "creation-name" to false,
            "creation-review" to false,
            "level-up-skill" to true,
            "level-up-spell" to true,
        )
        val expected = steps

        // When
        val actual = steps.mapValues { (recorded, _) -> RecordedView.of(recorded).creation.isLevelUp }

        // Then
        assertEquals(expected, actual)
    }
}
