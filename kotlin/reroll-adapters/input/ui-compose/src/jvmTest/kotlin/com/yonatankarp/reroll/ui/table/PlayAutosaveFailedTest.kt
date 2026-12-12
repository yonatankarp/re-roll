package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.NOON
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the old road whose autosave fails, the disk full, and what the page tells until a save is kept again.
class PlayAutosaveFailedTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val fullDisk = Chest(refusal = "the disk is full")

    private fun aRunOnTheOldRoad(chest: Chest = fullDisk) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(chest = chest), table, worker, StoppedClock(NOON))
            .also { table.advanceUntilIdle() }

    private fun PlayHolder.chooseOption(option: Option.Id) {
        choose(screen.value.page!!.numbered.first { it.option == option })
        table.advanceUntilIdle()
    }

    @Test
    fun `a run whose autosave fails says why`() {
        // Given
        val holder = aRunOnTheOldRoad()
        val expected = PlayScreen.Note.AutosaveFailed("the disk is full")

        // When
        holder.chooseOption(UP_THE_HILL)
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed autosave is told no more once the next answer is kept`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { chooseOption(UP_THE_HILL) }
        fullDisk.refusal = null
        val expected: PlayScreen.Note? = null

        // When
        holder.chooseOption(holder.screen.value.page!!.numbered.first().option)
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed autosave gives way to the players save once it is kept`() {
        // Given
        val holder = aRunOnTheOldRoad().apply { chooseOption(UP_THE_HILL) }
        fullDisk.refusal = null
        val expected = PlayScreen.Note.Saved

        // When
        holder.save()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed autosave is not told over the run started again`() {
        // Given
        val holder = aRunOnTheOldRoad().apply {
            chooseOption(UP_THE_HILL)
            restart()
        }
        val expected: PlayScreen.Note? = null

        // When
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = holder.screen.value.note

        // Then
        assertEquals(expected, actual)
    }
}
