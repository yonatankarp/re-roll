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
}
