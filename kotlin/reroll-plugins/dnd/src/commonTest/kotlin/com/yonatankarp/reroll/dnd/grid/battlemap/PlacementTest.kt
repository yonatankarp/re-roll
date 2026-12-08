package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.actors
import com.yonatankarp.reroll.dnd.grid.byName
import kotlin.test.Test
import kotlin.test.assertEquals

class PlacementTest {
    private class Row(
        val party: Int,
        val enemies: Int,
        val expectedGrid: GridSize,
        val expectedPositions: Map<String, Square>,
    )

    @Test
    fun `the two sides face each other six to a row each row centred`() {
        // Given: so many party members p1, p2… and enemies e1, e2…
        val table = listOf(
            Row(party = 0, enemies = 0, expectedGrid = GridSize(10, 9), expectedPositions = emptyMap()),
            Row(
                party = 1, enemies = 0, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf("p1" to Square(4, 7)),
            ),
            Row(
                party = 0, enemies = 1, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf("e1" to Square(4, 1)),
            ),
            Row(
                party = 1, enemies = 1, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf("p1" to Square(4, 7), "e1" to Square(4, 1)),
            ),
            Row(
                party = 2, enemies = 1, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf("p1" to Square(3, 7), "p2" to Square(5, 7), "e1" to Square(4, 1)),
            ),
            Row(
                party = 3, enemies = 2, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf(
                    "p1" to Square(2, 7), "p2" to Square(4, 7), "p3" to Square(6, 7), "e1" to Square(3, 1),
                    "e2" to Square(5, 1),
                ),
            ),
            Row(
                party = 4, enemies = 2, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "e1" to Square(3, 1), "e2" to Square(5, 1),
                ),
            ),
            Row(
                party = 4, enemies = 3, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "e1" to Square(2, 1), "e2" to Square(4, 1), "e3" to Square(6, 1),
                ),
            ),
            Row(
                party = 4, enemies = 4, expectedGrid = GridSize(10, 9),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "e1" to Square(1, 1), "e2" to Square(3, 1), "e3" to Square(5, 1), "e4" to Square(7, 1),
                ),
            ),
            Row(
                party = 5, enemies = 5, expectedGrid = GridSize(12, 9),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "p5" to Square(9, 7), "e1" to Square(1, 1), "e2" to Square(3, 1), "e3" to Square(5, 1),
                    "e4" to Square(7, 1), "e5" to Square(9, 1),
                ),
            ),
            Row(
                party = 6, enemies = 6, expectedGrid = GridSize(14, 9),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "p5" to Square(9, 7), "p6" to Square(11, 7), "e1" to Square(1, 1), "e2" to Square(3, 1),
                    "e3" to Square(5, 1), "e4" to Square(7, 1), "e5" to Square(9, 1), "e6" to Square(11, 1),
                ),
            ),
            Row(
                party = 7, enemies = 1, expectedGrid = GridSize(14, 10),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "p5" to Square(9, 7), "p6" to Square(11, 7), "p7" to Square(6, 8), "e1" to Square(6, 1),
                ),
            ),
            Row(
                party = 1, enemies = 7, expectedGrid = GridSize(14, 10),
                expectedPositions = mapOf(
                    "p1" to Square(6, 8), "e1" to Square(1, 2), "e2" to Square(3, 2), "e3" to Square(5, 2),
                    "e4" to Square(7, 2), "e5" to Square(9, 2), "e6" to Square(11, 2), "e7" to Square(6, 1),
                ),
            ),
            Row(
                party = 6, enemies = 12, expectedGrid = GridSize(14, 10),
                expectedPositions = mapOf(
                    "p1" to Square(1, 8), "p2" to Square(3, 8), "p3" to Square(5, 8), "p4" to Square(7, 8),
                    "p5" to Square(9, 8), "p6" to Square(11, 8), "e1" to Square(1, 2), "e2" to Square(3, 2),
                    "e3" to Square(5, 2), "e4" to Square(7, 2), "e5" to Square(9, 2), "e6" to Square(11, 2),
                    "e7" to Square(1, 1), "e8" to Square(3, 1), "e9" to Square(5, 1), "e10" to Square(7, 1),
                    "e11" to Square(9, 1), "e12" to Square(11, 1),
                ),
            ),
            Row(
                party = 12, enemies = 13, expectedGrid = GridSize(14, 12),
                expectedPositions = mapOf(
                    "p1" to Square(1, 9), "p2" to Square(3, 9), "p3" to Square(5, 9), "p4" to Square(7, 9),
                    "p5" to Square(9, 9), "p6" to Square(11, 9), "p7" to Square(1, 10), "p8" to Square(3, 10),
                    "p9" to Square(5, 10), "p10" to Square(7, 10), "p11" to Square(9, 10), "p12" to Square(11, 10),
                    "e1" to Square(1, 3), "e2" to Square(3, 3), "e3" to Square(5, 3), "e4" to Square(7, 3),
                    "e5" to Square(9, 3), "e6" to Square(11, 3), "e7" to Square(1, 2), "e8" to Square(3, 2),
                    "e9" to Square(5, 2), "e10" to Square(7, 2), "e11" to Square(9, 2), "e12" to Square(11, 2),
                    "e13" to Square(6, 1),
                ),
            ),
            Row(
                party = 13, enemies = 4, expectedGrid = GridSize(14, 11),
                expectedPositions = mapOf(
                    "p1" to Square(1, 7), "p2" to Square(3, 7), "p3" to Square(5, 7), "p4" to Square(7, 7),
                    "p5" to Square(9, 7), "p6" to Square(11, 7), "p7" to Square(1, 8), "p8" to Square(3, 8),
                    "p9" to Square(5, 8), "p10" to Square(7, 8), "p11" to Square(9, 8), "p12" to Square(11, 8),
                    "p13" to Square(6, 9), "e1" to Square(3, 1), "e2" to Square(5, 1), "e3" to Square(7, 1),
                    "e4" to Square(9, 1),
                ),
            ),
            Row(
                party = 5, enemies = 9, expectedGrid = GridSize(14, 10),
                expectedPositions = mapOf(
                    "p1" to Square(2, 8), "p2" to Square(4, 8), "p3" to Square(6, 8), "p4" to Square(8, 8),
                    "p5" to Square(10, 8), "e1" to Square(1, 2), "e2" to Square(3, 2), "e3" to Square(5, 2),
                    "e4" to Square(7, 2), "e5" to Square(9, 2), "e6" to Square(11, 2), "e7" to Square(4, 1),
                    "e8" to Square(6, 1), "e9" to Square(8, 1),
                ),
            ),
        )
        val expected = table.map { it.expectedGrid to it.expectedPositions }

        // When
        val actual = table.map { row ->
            val placement = Placement.sides(actors("p", row.party), actors("e", row.enemies))
            placement.grid to placement.positions.byName()
        }

        // Then
        assertEquals(expected, actual)
    }
}
