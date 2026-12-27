package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A wall five squares long that meets the edge of a field of 30 by 30, the fighter on the edge on one side of it and
// a goblin on the edge two squares past it: the goblin has Total Cover down the edge and is no target. A second goblin
// in the open, eight squares from the fighter on its side of the wall, is shot instead.

private val SHORTBOW_KEY = "weapon:srd52:item/shortbow"
private val MOVE = Option(Option.Id("move"), "Move (30 ft left)")

private val FIELD = List(30) { ".".repeat(30) }

private val ONLY_THE_GOBLIN_IN_THE_OPEN =
    listOf(attackOption(SHORTBOW_KEY, GOBLIN_2, "unhurt"), SECOND_WIND_OPTION, MOVE) + THE_PLAYERS_TACTICS +
        studyOption(GOBLIN) + studyOption(GOBLIN_2) + TurnChoice.Pass.option

private fun theFightersOptions(wall: List<Square>, fighter: Square, goblin: Square, inTheOpen: Square): List<Option> {
    val fight = anArena(
        thePlayer(SRD_FIGHTER) to fighter, aGoblin() to goblin, aGoblin(GOBLIN_2) to inTheOpen,
        terrain = terrainOf(FIELD.marked('#', *wall.toTypedArray())),
    )
    return requireNotNull(ARENA_RULES.nextDecision(fight)).options
}

class AttackMapEdgeTest {
    @Test
    fun `a goblin past a wall on the top edge is no target down the edge`() {
        // Given
        val expected = ONLY_THE_GOBLIN_IN_THE_OPEN

        // When
        val actual = theFightersOptions((0..4).map { Square(3, it) }, Square(1, 0), Square(5, 0), Square(1, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past a wall on the bottom edge is no target down the edge`() {
        // Given
        val expected = ONLY_THE_GOBLIN_IN_THE_OPEN

        // When
        val actual = theFightersOptions((25..29).map { Square(3, it) }, Square(1, 29), Square(5, 29), Square(1, 21))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past a wall on the left edge is no target down the edge`() {
        // Given
        val expected = ONLY_THE_GOBLIN_IN_THE_OPEN

        // When
        val actual = theFightersOptions((0..4).map { Square(it, 3) }, Square(0, 1), Square(0, 5), Square(8, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past a wall on the right edge is no target down the edge`() {
        // Given
        val expected = ONLY_THE_GOBLIN_IN_THE_OPEN

        // When
        val actual = theFightersOptions((25..29).map { Square(it, 3) }, Square(29, 1), Square(29, 5), Square(21, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin past a wall is no target from a corner of the field`() {
        // Given
        val corners = listOf(
            listOf(Square(0, 0), Square(4, 0), Square(0, 8)) to (0..4).map { Square(2, it) },
            listOf(Square(29, 0), Square(25, 0), Square(29, 8)) to (0..4).map { Square(27, it) },
            listOf(Square(0, 29), Square(4, 29), Square(0, 21)) to (25..29).map { Square(2, it) },
            listOf(Square(29, 29), Square(25, 29), Square(29, 21)) to (25..29).map { Square(27, it) },
        )
        val expected = List(4) { ONLY_THE_GOBLIN_IN_THE_OPEN }

        // When
        val actual = corners.map { (at, wall) -> theFightersOptions(wall, at[0], at[1], at[2]) }

        // Then
        assertEquals(expected, actual)
    }
}
