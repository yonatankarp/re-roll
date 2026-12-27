package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StoryReadTest {
    private val goblin = requireNotNull(ContentId.parse("d6-base:foe/goblin"))
    private val ghost = requireNotNull(ContentId.parse("d6-base:foe/ghost"))

    @Test
    fun `an adventure cannot be refused for nothing`() {
        // Given
        val expected = "An adventure is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { StoryRead.Refused(emptyList(), listOf(goblin)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a refused adventure keeps what is wrong and what it names when the callers lists change`() {
        // Given
        val findings = mutableListOf<StoryRead.Finding>(StoryRead.Finding.NoScenes)
        val references = mutableListOf(goblin)
        val refused = StoryRead.Refused(findings, references)
        val expected = listOf<StoryRead.Finding>(StoryRead.Finding.NoScenes) to listOf(goblin)

        // When
        findings += StoryRead.Finding.BeatsTooHeavy
        references += ghost
        val actual = refused.findings to refused.references

        // Then
        assertEquals(expected, actual)
    }
}
