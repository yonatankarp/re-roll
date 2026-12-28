package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// An area's points of origin are kept where they lie on the fight's map of 30 by 30, its edges included, and dropped
// past them, where whole numbers are the grid's lines.
class AreaPointsOnTheMapTest {
    @Test
    fun `points on the map's edges are kept and points past them are dropped`() {
        // Given: the west edge, the south-east corner, then a point past the west edge and one past the south edge
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(0, 0))
        val points = listOf(0.0 to 5.0, 30.0 to 30.0, -1.0 to 5.0, 5.0 to 31.0)
        val expected = listOf(0.0 to 5.0, 30.0 to 30.0)

        // When
        val actual = fight.onTheMap(points)

        // Then
        assertEquals(expected, actual)
    }
}
