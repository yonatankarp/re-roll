package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.blackbox.Played
import kotlin.test.Test
import kotlin.test.assertEquals

// Milestone A: the d6 black-box cases recorded from the old game, each command played through the black box over the
// d6 packs as they ship, show the recorded core screens and refusals, and of what is drawn around them the recorded log,
// small print, party and whether the hero died. Which cases there are, and which milestone each must pass by, is the
// corpus's to say.
class BlackBoxCorpusTest {
    @Test
    fun `the d6 cases kept are those the corpus lists`() {
        // Given
        val expected = corpus.filter { it.pack == "d6" }.map { it.adventure to it.name }.sortedBy { it.toString() }

        // When
        val actual = keptCases("d6").sortedBy { it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every d6 case is recorded under the runners contract as what the corpus lists it as`() {
        // Given
        val listed = corpus.filter { it.pack == "d6" }
        val expected = listed.toList()

        // When
        val actual = listed.map { Case.of(it.pack, it.adventure, it.name).listed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every d6 case of milestone A shows its recorded screens and refusals`() {
        // Given
        val cases = casesFor("d6", "A")
        val expected = cases.map { it.listed to it.shown }

        // When
        val actual = cases.map { it.listed to it.played() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin ambush restarted from another seed after its ending shows the recorded screens`() {
        // Given
        val case = Case.of("d6", "goblin-ambush", "restart")
        val expected = case.shown

        // When
        val actual = case.played()

        // Then
        assertEquals(expected, actual)
    }

    // Steps 5 to 7 list the saves, delete the first and list them again, which the session layer owes. The first save
    // is still there, so step 8 takes it up where the old game found none: the run where it was saved, as step 2
    // showed it. Steps 9 and 10 are as recorded.
    @Test
    fun `a goblin ambush saved twice shows the recorded screens but where listing and deleting saves are owed`() {
        // Given
        val case = Case.of("d6", "goblin-ambush", "saves-listing")
        val expected = case.shown.take(4) + case.commands.subList(4, 7).map(Played::Owed) + case.shown[1] + case.shown.drop(8)

        // When
        val actual = case.played()

        // Then
        assertEquals(expected, actual)
    }
}
