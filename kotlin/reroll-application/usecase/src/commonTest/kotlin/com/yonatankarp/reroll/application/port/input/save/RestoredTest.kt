package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.kernel.content.Issue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RestoredTest {
    private val unknownScene = Issue("lighthouse", "scenes.yaml", "unknown scene \"attic\"")
    private val missingPlugin = Issue("d6-base", null, "missing plugin")
    private val anotherAdventure = Loaded.Finding.AnotherAdventure(LIGHTHOUSE, GOBLIN_AMBUSH)

    @Test
    fun `a save whose adventure cannot be opened keeps its issues when the callers list changes`() {
        // Given
        val issues = mutableListOf(unknownScene)
        val unplayable = Restored.Unplayable(issues)
        val expected = listOf(unknownScene)

        // When
        issues += missingPlugin
        val actual = unplayable.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a saves adventure cannot be unplayable for nothing`() {
        // Given
        val expected = "An adventure is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Restored.Unplayable(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save refused keeps its findings when the callers list changes`() {
        // Given
        val findings = mutableListOf<Loaded.Finding>(anotherAdventure)
        val refused = Restored.Refused(findings)
        val expected = listOf(anotherAdventure)

        // When
        findings += Loaded.Finding.Unreadable(SaveFlaw.Garbled)
        val actual = refused.findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cannot be refused for nothing`() {
        // Given
        val expected = "A save is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Restored.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
