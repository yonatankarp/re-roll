package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.grid.text
import kotlin.test.Test
import kotlin.test.assertEquals

class TerrainTest {
    // On open ground a square two away has no cover and the next square costs 5 feet: the open rows of CoverTest and
    // ReachTest. Difficult terrain or cover on the square between would change both.
    @Test
    fun `what is added to the sets it was built from later changes nothing`() {
        // Given
        val difficult = mutableSetOf<Square>()
        val half = mutableSetOf<Square>()
        val threeQuarters = mutableSetOf<Square>()
        val terrain = Terrain(GridSize(3, 1), Walls(emptySet(), emptySet()), difficult, half, threeQuarters)
        val expected = Cover.None to 5

        // When
        difficult += Square(1, 0)
        half += Square(1, 0)
        threeQuarters += Square(1, 0)
        val reach =
            terrain.reachable(
                Square(0, 0), 5, blocked = emptySet(), occupied = emptySet(), squeeze = false, jump = null,
            )
        val actual = terrain.cover(Square(0, 0), Square(2, 0), emptySet()) to reach.single().feet

        // Then
        assertEquals(expected, actual)
    }

    // The ground the corners are opened on is the same ground otherwise: its difficult terrain still costs double
    // (ReachDifficultTerrainTest's "@~~." at 10 feet) and its cover squares still cover (CoverTest's "@.h.." and
    // "@.t.." maps, at the fourth square of the top row).
    @Test
    fun `opening corners keeps the difficult terrain and the cover`() {
        // Given
        val rough = terrainOf(listOf("s~~."))
        val half = terrainOf(listOf("F.h..", ".....", "..h..", "....."))
        val threeQuarters = terrainOf(listOf("F.t..", ".....", "..t..", "....."))
        val start = Square(0, 0)
        val expected = Triple(listOf("1,0/10/1,0"), Cover.Half, Cover.ThreeQuarters)

        // When
        val reach = rough.opening(listOf(start), emptyList())
            .reachable(start, 10, blocked = emptySet(), occupied = emptySet(), squeeze = false, jump = null)
        val actual = Triple(
            reach.map { it.text() },
            half.opening(listOf(start), emptyList()).cover(start, Square(3, 0), emptySet()),
            threeQuarters.opening(listOf(start), emptyList()).cover(start, Square(3, 0), emptySet()),
        )

        // Then
        assertEquals(expected, actual)
    }

    // The same answers as on bare ground, above: nothing on a square that is not on the grid is ever asked about.
    // The terrain holds whatever squares it is given.
    @Test
    fun `squares off the grid are held and change nothing`() {
        // Given
        val off = setOf(Square(9, 9))
        val terrain = Terrain(GridSize(3, 1), Walls(off, emptySet()), difficult = off, half = off, threeQuarters = off)
        val expected = Cover.None to 5

        // When
        val reach =
            terrain.reachable(
                Square(0, 0), 5, blocked = emptySet(), occupied = emptySet(), squeeze = false, jump = null,
            )
        val actual = terrain.cover(Square(0, 0), Square(2, 0), emptySet()) to reach.single().feet

        // Then
        assertEquals(expected, actual)
    }
}
