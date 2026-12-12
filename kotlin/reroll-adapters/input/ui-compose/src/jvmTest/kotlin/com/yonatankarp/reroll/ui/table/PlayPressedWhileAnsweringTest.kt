package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.HeldWorker
import com.yonatankarp.reroll.ui.fixtures.HoldingRestarts
import com.yonatankarp.reroll.ui.fixtures.LOOSE_AN_ARROW
import com.yonatankarp.reroll.ui.fixtures.NOON
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.WatchedRestarts
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// A save, or a start again the player was asked about, pressed on the old road while the game still works on the
// answer before: it waits for the answer and is done once it is.
class PlayPressedWhileAnsweringTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val savedAtNoon = SaveName(PluginId.of(THE_OLD_ROAD), "2026-12-08T12:00:00Z")

    private fun aRunOnTheOldRoad(chest: Chest = Chest(), restarts: WatchedRestarts = WatchedRestarts()) =
        playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(chest = chest, restarts = restarts), table, worker, StoppedClock(NOON))
            .also { table.advanceUntilIdle() }

    /** [option] chosen on the page shown, the game left to work on it. */
    private fun PlayHolder.pressing(option: Option.Id) = choose(screen.value.page!!.numbered.first { it.option == option })

    /** The run taken up, or none when nothing was. */
    private val Restored.session: Session?
        get() = when (this) {
            is Restored.Playing -> session
            Restored.NoSuchSave, is Restored.NotRead, is Restored.Unplayable, is Restored.Refused -> null
        }

    @Test
    fun `a save pressed while an answer is worked on keeps the run the answer led to`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest)
        val expected: Session = aWalkIntoTheFight()

        // When
        holder.pressing(UP_THE_HILL)
        holder.save()
        table.advanceUntilIdle()
        val actual = chest(savedAtNoon).session

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save pressed while an answer that ends the story is worked on saves nothing`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest).apply {
            pressing(UP_THE_HILL)
            table.advanceUntilIdle()
        }
        val expected = emptyList<String>()

        // When
        holder.pressing(LOOSE_AN_ARROW)
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starting again as asked while an answer is worked on starts again from the run the answer led to`() {
        // Given
        val restarts = WatchedRestarts()
        val holder = aRunOnTheOldRoad(restarts = restarts)
        val expected = listOf<Session>(aWalkIntoTheFight())

        // When
        holder.pressing(UP_THE_HILL)
        holder.restart()
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = restarts.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a save and a start again pressed while an answer is worked on only the later is done`() {
        // Given
        val chest = Chest()
        val restarts = WatchedRestarts()
        val holder = aRunOnTheOldRoad(chest, restarts)
        val expected = Pair(emptyList<String>(), 1)

        // When
        holder.pressing(UP_THE_HILL)
        holder.save()
        holder.restart()
        holder.startAgain()
        table.advanceUntilIdle()
        val actual = Pair(chest.saved.toList(), restarts.asked.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second save pressed while the first is written saves once`() {
        // Given
        val chest = Chest()
        val holder = aRunOnTheOldRoad(chest)
        val expected = listOf("2026-12-08T12:00:00Z")

        // When
        holder.save()
        holder.save()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save pressed while a start again that waited for an answer is worked on saves nothing`() {
        // Given
        val answering = HeldWorker(free = true)
        val chest = Chest()
        val holder = playHolder(
            cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(chest = chest, restarts = HoldingRestarts(answering)), table, answering,
            StoppedClock(NOON),
        ).also { table.advanceUntilIdle() }
        answering.hold()
        holder.pressing(UP_THE_HILL)
        holder.restart()
        holder.startAgain()
        answering.letGo()
        table.advanceUntilIdle()
        val expected = emptyList<String>()

        // When
        holder.save()
        answering.letGo()
        table.advanceUntilIdle()
        val actual = chest.saved.toList()

        // Then
        assertEquals(expected, actual)
    }
}
