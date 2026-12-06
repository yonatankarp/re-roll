package com.yonatankarp.reroll.dnd.grid

import kotlin.test.Test
import kotlin.test.assertEquals

class TerrainTest {
    // On open ground a square two away has no cover and the next square costs 5 feet: the oracles' "F..." and
    // "s...." rows. Difficult terrain or cover on the square between would change both.
    @Test
    fun whatIsAddedToTheSetsItWasBuiltFromLaterChangesNothing() {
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
        val reach = terrain.reachable(Square(0, 0), 5, blocked = emptySet(), occupied = emptySet(), squeeze = false)
        val actual = terrain.cover(Square(0, 0), Square(2, 0), emptySet()) to reach.single().feet

        // Then
        assertEquals(expected, actual)
    }

    // The ground the corners are opened on is the same ground otherwise: its difficult terrain still costs double
    // (the reach oracle's "s~~." at 10 feet) and its cover squares still cover (the cover oracle's "F.h.." and
    // "F.t.." maps, at the fourth square of the top row).
    @Test
    fun openingCornersKeepsTheDifficultTerrainAndTheCover() {
        // Given
        val rough = terrainOf(listOf("s~~."))
        val half = terrainOf(listOf("F.h..", ".....", "..h..", "....."))
        val threeQuarters = terrainOf(listOf("F.t..", ".....", "..t..", "....."))
        val start = Square(0, 0)
        val expected = Triple(listOf("1,0/10/1,0"), Cover.Half, Cover.ThreeQuarters)

        // When
        val reach = rough.opening(listOf(start), emptyList())
            .reachable(start, 10, blocked = emptySet(), occupied = emptySet(), squeeze = false)
        val actual = Triple(
            reach.map { it.text() },
            half.opening(listOf(start), emptyList()).cover(start, Square(3, 0), emptySet()),
            threeQuarters.opening(listOf(start), emptyList()).cover(start, Square(3, 0), emptySet()),
        )

        // Then
        assertEquals(expected, actual)
    }

    // The same answers as on bare ground, above: nothing on a square that is not on the grid is ever asked about.
    // Kept as the TypeScript game has it, which holds whatever squares it is given.
    @Test
    fun squaresOffTheGridAreHeldAndChangeNothing() {
        // Given
        val off = setOf(Square(9, 9))
        val terrain = Terrain(GridSize(3, 1), Walls(off, emptySet()), difficult = off, half = off, threeQuarters = off)
        val expected = Cover.None to 5

        // When
        val reach = terrain.reachable(Square(0, 0), 5, blocked = emptySet(), occupied = emptySet(), squeeze = false)
        val actual = terrain.cover(Square(0, 0), Square(2, 0), emptySet()) to reach.single().feet

        // Then
        assertEquals(expected, actual)
    }
}
