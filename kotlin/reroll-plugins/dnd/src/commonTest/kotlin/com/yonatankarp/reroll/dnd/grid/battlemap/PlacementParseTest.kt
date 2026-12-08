package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A placement read back from what a save holds: every creature's square on its grid, or none.

private val ROAD = GridSize(16, 11)
private val PLAYER = ActorId.PLAYER
private val GOBLIN = ActorId("goblin")
private val ARCHER = ActorId("goblin-archer")

class PlacementParseTest {
    @Test
    fun `a placement on the road keeps its grid and every square`() {
        // Given
        val positions = mapOf(PLAYER to Square(2, 4), GOBLIN to Square(9, 4), ARCHER to Square(15, 10))
        val expected = ROAD to positions

        // When
        val placement = Placement.parse(ROAD, positions)
        val actual = placement?.grid to placement?.positions

        // Then
        assertEquals<Pair<GridSize?, Map<ActorId, Square>?>>(expected, actual)
    }

    @Test
    fun `a placement keeps its squares whatever becomes of the map given`() {
        // Given
        val positions = mutableMapOf(PLAYER to Square(2, 4))
        val expected = mapOf(PLAYER to Square(2, 4))

        // When
        val placement = Placement.parse(ROAD, positions)
        positions[GOBLIN] = Square(9, 4)
        val actual = placement?.positions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature past the road's right edge first is refused`() {
        // Given
        val positions = mapOf(GOBLIN to Square(16, 4), PLAYER to Square(2, 4), ARCHER to Square(9, 9))

        // When
        val actual = Placement.parse(ROAD, positions)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a creature past the road's bottom edge in the middle is refused`() {
        // Given
        val positions = mapOf(PLAYER to Square(2, 4), GOBLIN to Square(9, 11), ARCHER to Square(9, 9))

        // When
        val actual = Placement.parse(ROAD, positions)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a creature off the road last is refused`() {
        // Given
        val positions = mapOf(PLAYER to Square(2, 4), ARCHER to Square(9, 9), GOBLIN to Square(20, 20))

        // When
        val actual = Placement.parse(ROAD, positions)

        // Then
        assertNull(actual)
    }
}
