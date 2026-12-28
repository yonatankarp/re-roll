package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.ROAD_MAP
import com.yonatankarp.reroll.ui.fixtures.StartsAt
import com.yonatankarp.reroll.ui.fixtures.THE_FORD_PINNED
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD_CHARTED
import com.yonatankarp.reroll.ui.fixtures.THE_VILLAGE_PINNED
import com.yonatankarp.reroll.ui.fixtures.WatchedAnswers
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.playHolder
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theRuns
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road charted, the ford and the village pinned: its chart is read with the page, and the pin chosen on it is
// the screen's state, until it is chosen again.
class JournalMapHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aChartedRun() = playHolder(
        cardOf(THE_OLD_ROAD),
        Opening.New(emptyMap()),
        theRuns(StartsAt(aWalkOnTheOldRoad(party = emptyList()).copy(map = THE_OLD_ROAD_CHARTED)), WatchedAnswers(), pictures = theGallery(Gallery())),
        table,
        worker,
    ).also { table.advanceUntilIdle() }

    @Test
    fun `the chart is read with the page`() {
        // Given
        val expected = setOf(ROAD_MAP)

        // When
        val actual = aChartedRun().screen.value.pieces.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pin chosen is the pin the map tells of`() {
        // Given
        val holder = aChartedRun()
        val expected = THE_VILLAGE_PINNED

        // When
        holder.pickPin(THE_VILLAGE_PINNED.scene)
        val actual = holder.screen.value.pinned

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another pin chosen takes the place of the one chosen before`() {
        // Given
        val holder = aChartedRun().apply { pickPin(THE_VILLAGE_PINNED.scene) }
        val expected = THE_FORD_PINNED

        // When
        holder.pickPin(THE_FORD_PINNED.scene)
        val actual = holder.screen.value.pinned

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chosen pin, chosen again, is put away`() {
        // Given
        val holder = aChartedRun().apply { pickPin(THE_VILLAGE_PINNED.scene) }
        val expected = null

        // When
        holder.pickPin(THE_VILLAGE_PINNED.scene)
        val actual = holder.screen.value.pinned

        // Then
        assertEquals(expected, actual)
    }
}
