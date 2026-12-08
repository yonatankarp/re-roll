package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.run.log.Resumption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class LoadedTest {
    private val anotherAdventure = Loaded.Finding.AnotherAdventure(LIGHTHOUSE, GOBLIN_AMBUSH)

    @Test
    fun `a save refused at a table keeps its findings when the callers list changes`() {
        // Given
        val findings = mutableListOf<Loaded.Finding>(anotherAdventure)
        val refused = Loaded.Refused(findings)
        val expected = listOf(anotherAdventure)

        // When
        findings += Loaded.Finding.Unreadable(SaveFlaw.Garbled)
        val actual = refused.findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save cannot be refused at a table for nothing`() {
        // Given
        val expected = "A save is refused for something"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Loaded.Refused(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the adventure being played cannot be found to be of another`() {
        // Given
        val expected = "A save of the adventure being played is of no other"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Loaded.Finding.AnotherAdventure(LIGHTHOUSE, PluginId.of("lighthouse"))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two findings of the same other adventure are equal`() {
        // Given
        val expected = anotherAdventure

        // When
        val actual = Loaded.Finding.AnotherAdventure(PluginId.of("lighthouse"), PluginId.of("goblin-ambush"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finding of another adventure differs from one of a save of another`() {
        // Given
        val expected = anotherAdventure

        // When
        val actual = Loaded.Finding.AnotherAdventure(PARLOUR, GOBLIN_AMBUSH)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a finding of another adventure differs from one at another table`() {
        // Given
        val expected = anotherAdventure

        // When
        val actual = Loaded.Finding.AnotherAdventure(LIGHTHOUSE, PARLOUR)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `two findings of a run that cannot be taken up for the same reason are equal`() {
        // Given
        val expected = Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart)

        // When
        val actual = Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a finding of a run that cannot be taken up differs from one for another reason`() {
        // Given
        val expected = Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart)

        // When
        val actual = Loaded.Finding.Unresumable(Resumption.Finding.StartedTwice)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `each finding of a save is told in its own words`() {
        // Given
        val expected = listOf(
            "The save file isn't a save",
            "This save is of the adventure \"lighthouse\", not \"goblin-ambush\"",
            "This save uses the \"tarot\" system, not \"d6\"",
            "The save has no run start",
            "The save starts its run more than once",
            "The save's run did not start from the seed it names",
            "The save answers a decision its run was not waiting on",
            "The save is damaged: what it holds cannot happen under the rules and the adventure as they are",
            "The save leaves its run before it settled",
        )

        // When
        val actual = listOf(
            Loaded.Finding.Unreadable(SaveFlaw.Garbled),
            anotherAdventure,
            Loaded.Finding.Unresumable(Resumption.Finding.AnotherSystem(PluginId.of("tarot"), PluginId.of("d6"))),
            Loaded.Finding.Unresumable(Resumption.Finding.NoRunStart),
            Loaded.Finding.Unresumable(Resumption.Finding.StartedTwice),
            Loaded.Finding.Unresumable(Resumption.Finding.AnotherSeed),
            Loaded.Finding.Unresumable(Resumption.Finding.AnsweredUnasked),
            Loaded.Finding.Unresumable(Resumption.Finding.Damaged),
            Loaded.Finding.Unresumable(Resumption.Finding.Unsettled),
        ).map { it.said }

        // Then
        assertEquals(expected, actual)
    }
}
