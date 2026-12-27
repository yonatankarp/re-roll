package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.Issue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RefusedTest {
    private val unknownScene = Issue("lighthouse", "scenes.yaml", "unknown scene \"attic\"")
    private val missingPlugin = Issue("d6-base", null, "missing plugin")

    @Test
    fun `an adventure refused keeps its issues when the callers list changes`() {
        // Given
        val issues = mutableListOf(unknownScene)
        val refused = Opened.Refused(issues)
        val expected = listOf(unknownScene)

        // When
        issues += missingPlugin
        val actual = refused.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure cannot be refused for nothing`() {
        // Given
        val expected = "An adventure is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Opened.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run refused keeps its issues when the callers list changes`() {
        // Given
        val issues = mutableListOf(unknownScene)
        val refused = Started.Refused(issues)
        val expected = listOf(unknownScene)

        // When
        issues += missingPlugin
        val actual = refused.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run cannot be refused for nothing`() {
        // Given
        val expected = "A run is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Started.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `settings refused keep their issues when the callers list changes`() {
        // Given
        val issues = mutableListOf(unknownScene)
        val refused = Offered.Refused(issues)
        val expected = listOf(unknownScene)

        // When
        issues += missingPlugin
        val actual = refused.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `settings cannot be refused for nothing`() {
        // Given
        val expected = "An adventure is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Offered.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
