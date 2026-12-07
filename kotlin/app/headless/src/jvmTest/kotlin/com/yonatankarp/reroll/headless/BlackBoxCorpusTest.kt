package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Command
import com.yonatankarp.reroll.blackbox.Played
import kotlin.test.Test
import kotlin.test.assertEquals

// Milestone A: the d6 black-box cases recorded from the old game, each command played through the black box over the
// d6 packs as they ship, show the recorded core screens and refusals.
class BlackBoxCorpusTest {
    @Test
    fun `the d6 cases kept are those the corpus lists`() {
        // Given
        val expected = corpus.filter { it[0] == "d6" }.map { it[1] to it[2] }.sortedBy { it.toString() }

        // When
        val actual = listOf("goblin-ambush", "haunted-house").flatMap { adventure -> casesOf(adventure).map { adventure to it } }
            .sortedBy { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `milestone A holds eleven goblin ambush cases and six haunted house cases`() {
        // Given
        val expected = listOf(11, 6)

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { casesFor(it, "A").size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every goblin ambush case of milestone A shows its recorded screens and refusals`() {
        // Given
        val cases = casesFor("goblin-ambush", "A")
        val expected = cases.map { it.name to it.shown }

        // When
        val actual = cases.map { it.name to it.played() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every haunted house case of milestone A shows its recorded screens and refusals`() {
        // Given
        val cases = casesFor("haunted-house", "A")
        val expected = cases.map { it.name to it.shown }

        // When
        val actual = cases.map { it.name to it.played() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush restarted from another seed after its ending shows the recorded screens`() {
        // Given
        val case = Case.of("goblin-ambush", "restart")
        val expected = case.shown

        // When
        val actual = case.played()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush saved twice shows the recorded screens until its saves are listed which the session layer owes`() {
        // Given
        val case = Case.of("goblin-ambush", "saves-listing")
        val expected = case.shown.take(4) + Played.Owed(Command.ListSaves)

        // When
        val actual = case.played().take(5)

        // Then
        assertEquals(expected, actual)
    }
}
