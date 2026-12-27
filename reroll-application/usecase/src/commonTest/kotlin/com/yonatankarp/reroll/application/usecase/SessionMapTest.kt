package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.THE_CHART
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.sceneId
import com.yonatankarp.reroll.application.fixtures.theChartedShelf
import com.yonatankarp.reroll.application.fixtures.theShelf
import com.yonatankarp.reroll.application.port.input.play.AdventureMap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// The map a session gives: the adventure's chart, each pin with its scene's title and whether the run has been there.
class SessionMapTest {
    @Test
    fun `a run on the shore has been to the shore and not yet up the stairs`() {
        // Given
        val expected = AdventureMap(
            THE_CHART,
            listOf(
                AdventureMap.Pin(sceneId("shore"), "Shore", visited = true, 20, 80),
                AdventureMap.Pin(sceneId("stairs"), "The Iron Stairs", visited = false, 60, 10),
            ),
        )

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-1", shelf = theChartedShelf()).map

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `climbing the stairs marks their pin visited`() {
        // Given
        val expected = listOf(true, true)

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-1", shelf = theChartedShelf()).answering("0").map?.pins?.map { it.visited }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that draws no map gives none`() {
        // Given
        val uncharted = theShelf()

        // When
        val actual = aRunOf(LIGHTHOUSE, "bot-1", shelf = uncharted).map

        // Then
        assertNull(actual)
    }
}
