package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.Issue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ContentTest {
    @Test
    fun `content cannot be refused for nothing`() {
        // Given
        val expected = "Content is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Content.Refused(emptyList<Issue>()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `refused content keeps its issues when the callers list changes`() {
        // Given
        val unknownFolder = Issue("p", "plugins/rules/p/x/a.yaml", "unknown content folder \"x\" for system coins")
        val notAList = Issue("p", "plugins/rules/p/cards/a.yaml", "must be a list")
        val issues = mutableListOf(unknownFolder)
        val refused = Content.Refused(issues)
        val expected = listOf(unknownFolder)

        // When
        issues += notAList
        val actual = refused.issues

        // Then
        assertEquals(expected, actual)
    }
}
