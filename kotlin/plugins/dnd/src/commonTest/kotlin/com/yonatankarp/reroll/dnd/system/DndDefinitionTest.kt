package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules say they are, apart from how they play.

class DndDefinitionTest {
    @Test
    fun `the rules go by their id and version`() {
        // Given
        val expected = "dnd5.5e 1.0.0"

        // When
        val actual = "${THE_RULES.definition.id} ${THE_RULES.definition.version}"

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check succeeds or fails`() {
        // Given
        val expected = listOf(SUCCESS, FAILURE)

        // When
        val actual = THE_RULES.definition.outcomes.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player chooses the difficulty alone as a game starts`() {
        // Given
        val expected = listOf(DIFFICULTY)

        // When
        val actual = THE_RULES.definition.settings.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the difficulty is story, normal or hard`() {
        // Given
        val chosen = listOf("story", "normal", "hard").map(Option::Id)
        val expected = chosen

        // When
        val actual = chosen.map { THE_RULES.definition.settings.single().resolve(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rules read no content folder yet`() {
        // Given
        val expected = emptySet<String>()

        // When
        val actual = THE_RULES.definition.contentKinds.keys

        // Then
        assertEquals(expected, actual)
    }
}
