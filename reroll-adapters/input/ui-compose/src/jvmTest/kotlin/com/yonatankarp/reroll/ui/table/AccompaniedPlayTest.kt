package com.yonatankarp.reroll.ui.table

import androidx.lifecycle.ViewModelStore
import com.yonatankarp.reroll.ui.fixtures.Ears
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.UP_THE_HILL
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

// A run on the old road, heard: the road first, and the fight up the hill path.
class AccompaniedPlayTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val ears = Ears()

    private fun aHeardRun() = playHolder(cardOf(THE_OLD_ROAD), Opening.New(emptyMap()), theRuns(), table, worker, Clock.System, ears)
        .also { table.testScheduler.advanceUntilIdle() }

    private fun PlayHolder.chooseOption() {
        choose(screen.value.page!!.numbered.first { it.option == UP_THE_HILL })
        table.testScheduler.advanceUntilIdle()
    }

    @Test
    fun `the run is followed from its start as just begun`() {
        // Given
        val expected: List<Pair<String?, Boolean>> = listOf(THE_ROAD_READS to true)

        // When
        aHeardRun()
        val actual = ears.followed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each answer is followed on to the scene it leads to`() {
        // Given
        val run = aHeardRun()
        val expected: List<Pair<String?, Boolean>> = listOf(THE_ROAD_READS to true, THE_AMBUSH_READS to false)

        // When
        run.chooseOption()
        val actual = ears.followed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again is followed as just begun`() {
        // Given
        val run = aHeardRun()
        run.chooseOption()
        val expected: Pair<String?, Boolean> = THE_ROAD_READS to true

        // When
        run.restart()
        run.startAgain()
        table.testScheduler.advanceUntilIdle()
        val actual = ears.followed.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the run is left as its screen goes`() {
        // Given
        val store = ViewModelStore().apply { put(PLAYING, aHeardRun()) }
        val expected = 1

        // When
        store.clear()
        val actual = ears.left

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val PLAYING = "playing"
    }
}
