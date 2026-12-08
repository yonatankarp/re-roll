package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_FERRY
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ORCHARD
import com.yonatankarp.reroll.ui.fixtures.cardOf
import kotlin.test.Test
import kotlin.test.assertEquals

class ShelfScreenTest {
    private val six = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD).map(::cardOf)

    // A title matches when it holds what is typed, in any case, without the spaces around it; nothing typed, or only
    // spaces, matches every title. A word of a blurb alone, the old road's pines, matches nothing.
    @Test
    fun `the shelf shows the adventures whose title holds what the filter wants`() {
        // Given
        val expected = mapOf(
            "" to listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD),
            "   " to listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD),
            "the" to listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE, THE_FERRY, THE_MILL, THE_ORCHARD),
            "OLD" to listOf(THE_OLD_ROAD),
            " mere lane " to listOf(MERE_LANE),
            "the l" to listOf(THE_LIGHTHOUSE, THE_FERRY),
            "rd's s" to listOf(THE_ORCHARD),
            "mere  lane" to emptyList(),
            "pines" to emptyList(),
            "no such adventure" to emptyList(),
        )

        // When
        val actual = expected.keys.associateWith { filter ->
            ShelfScreen.Listed(six, filter = filter).shown.map { it.id.value }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the filter is offered only past a handful of adventures`() {
        // Given
        val expected = mapOf(0 to false, 1 to false, 5 to false, 6 to true)

        // When
        val actual = expected.keys.associateWith { count -> ShelfScreen.Listed(six.take(count)).filterable }

        // Then
        assertEquals(expected, actual)
    }
}
