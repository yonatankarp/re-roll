package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The journal is open over the game screen as its state, at the tab last shown, and its leads are marked new until
// they have been looked at. On the old road the village's brand is found as the run starts, and the goblins' feathers
// in the fight up the hill path.
class JournalHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunOnTheOldRoad(answers: WatchedAnswers = WatchedAnswers(), chest: Chest = Chest(), opening: Opening = Opening.New(emptyMap())) =
        PlayHolder(cardOf(THE_OLD_ROAD), opening, theRuns(answers = answers, chest = chest), table, worker).also { table.advanceUntilIdle() }

    private fun PlayHolder.upTheHill() = apply {
        choose(screen.value.page!!.numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
    }

    @Test
    fun `the journal opens over the page at its story`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = PlayScreen.Open.Journal to PlayScreen.JournalTab.Story

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.let { it.open to it.tab }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal does not open while no page is shown, as when the adventure cannot be played`() {
        // Given
        val holder = PlayHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(WatchedStarts(opens = false)), table, worker)
        table.advanceUntilIdle()
        val expected: PlayScreen.Open? = null

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opens in place of the party's drawer`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { toggleParty() }
        val expected = PlayScreen.Open.Journal

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal does not open over a question`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { restart() }
        val expected = PlayScreen.Open.Restarting

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal's keys pressed again put it away`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { toggleJournal() }
        val expected: PlayScreen.Open? = null

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is chosen behind the journal`() {
        // Given
        val answers = WatchedAnswers()
        val holder = aRunOnTheOldRoad(answers).apply { toggleJournal() }
        val expected = emptyList<Option.Id>()

        // When
        holder.upTheHill()
        val actual = answers.asked.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal shows the tab asked for`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { toggleJournal() }
        val expected = PlayScreen.JournalTab.Leads

        // When
        holder.showTab(PlayScreen.JournalTab.Leads)
        val actual = holder.screen.value.tab

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no tab is shown while the journal is put away`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = PlayScreen.JournalTab.Story

        // When
        holder.showTab(PlayScreen.JournalTab.Leads)
        val actual = holder.screen.value.tab

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opens again at the tab it was left at`() {
        // Given
        val holder = aRunOnTheOldRoad().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
            close()
        }
        val expected = PlayScreen.Open.Journal to PlayScreen.JournalTab.Leads

        // When
        holder.toggleJournal()
        val actual = holder.screen.value.let { it.open to it.tab }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clue found as the run starts is no news`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = false

        // When
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clue found after the run began is news`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = true

        // When
        holder.upTheHill()
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues are seen once the leads looked at are put away`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
        }
        val expected = false

        // When
        holder.close()
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues are seen once the leads looked at give way to the story`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
        }
        val expected = false

        // When
        holder.showTab(PlayScreen.JournalTab.Story)
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues are seen once the leads looked at give way to the rolls`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
        }
        val expected = false

        // When
        holder.showTab(PlayScreen.JournalTab.Rolls)
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues are seen once the leads looked at give way to the party's drawer`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
        }
        val expected = false

        // When
        holder.toggleParty()
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues stay new while they are looked at`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply { toggleJournal() }
        val expected = true

        // When
        holder.showTab(PlayScreen.JournalTab.Leads)
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues stay new when only the story was looked at`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply { toggleJournal() }
        val expected = true

        // When
        holder.close()
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clues of a run taken up again are no news`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(at = "fight").copy(taken = 1), "kept") }
        val expected = false

        // When
        val holder = aRunOnTheOldRoad(chest = chest, opening = Opening.Load(SaveName(PluginId.of(THE_OLD_ROAD), "kept")))
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clue found after a run started again began is news, whatever was seen of the run before`() {
        // Given
        val holder = aRunOnTheOldRoad().upTheHill().apply {
            toggleJournal()
            showTab(PlayScreen.JournalTab.Leads)
            close()
            restart()
            startAgain()
        }
        table.advanceUntilIdle()
        val expected = true

        // When
        holder.upTheHill()
        val actual = holder.screen.value.newLeads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the journal opened while an answer is worked on stays open over the page the answer leads to`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.choose(holder.screen.value.page!!.numbered.first { it.option == UP_THE_HILL })
        holder.toggleJournal()
        val expected = PlayScreen.Open.Journal

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }
}
