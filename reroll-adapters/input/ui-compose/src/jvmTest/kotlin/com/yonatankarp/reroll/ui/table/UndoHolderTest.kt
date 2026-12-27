package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DUCK_INTO_THE_DITCH
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.RUN_FOR_IT
import com.yonatankarp.reroll.ui.fixtures.STAND_FIRM
import com.yonatankarp.reroll.ui.fixtures.SWING_THE_BLADE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedStarts
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// Taking back the last choice, as the session allows, and what the screen shows of it.
class UndoHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aRunOnTheOldRoad(forgiving: Boolean = true, chest: Chest = Chest()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(WatchedStarts(forgiving = forgiving), chest = chest), table, worker)
            .also { table.advanceUntilIdle() }

    private fun PlayHolder.upTheHill() {
        choose(checkNotNull(screen.value.page).numbered.first { it.option == UP_THE_HILL })
        table.advanceUntilIdle()
    }

    private fun PlayHolder.undoing() {
        undo()
        table.advanceUntilIdle()
    }

    @Test
    fun `taking back the last choice shows the page before it`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        val expected = Page.of(aWalkOnTheOldRoad(forgiving = true))

        // When
        holder.undoing()
        val actual = holder.screen.value.page

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice taken back is kept under the run's autosave`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest = chest)
        holder.upTheHill()
        val expected = aWalkOnTheOldRoad(forgiving = true)

        // When
        holder.undoing()
        val actual = chest.autosaved.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice taken back is told`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        val expected = PlayScreen.Note.Undone

        // When
        holder.undoing()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice taken back whose autosave fails tells the autosave failed`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest = chest)
        holder.upTheHill()
        chest.refusal = DISK_FULL
        val expected = PlayScreen.Note.AutosaveFailed(DISK_FULL)

        // When
        holder.undoing()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a choice the run's settings do not forgive is refused in the session's words`() {
        // Given
        val holder = aRunOnTheOldRoad(forgiving = false)
        holder.upTheHill()
        val expected = Undone.Reason.NotAllowed.said

        // When
        holder.undoing()
        val actual = holder.screen.value.refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the run's start there is nothing to take back`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = Undone.Reason.NothingToUndo.said

        // When
        holder.undoing()
        val actual = holder.screen.value.refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo pressed in the menu puts the menu away`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        holder.toggleMenu()
        val expected = null

        // When
        holder.undoing()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `undo keeps the party's drawer open over the page it takes back to`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        holder.toggleParty()
        val expected = PlayScreen.Open.Party

        // When
        holder.undoing()
        val actual = holder.screen.value.open

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is taken back while a question is put`() {
        // Given
        val holder = aRunOnTheOldRoad()
        holder.upTheHill()
        holder.leave()
        val expected = listOf(LOOSE_AN_ARROW, SWING_THE_BLADE, DUCK_INTO_THE_DITCH, STAND_FIRM, RUN_FOR_IT)

        // When
        holder.undoing()
        val actual = holder.screen.value.page?.numbered?.map { it.option }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val DISK_FULL = "the disk is full"
    }
}
