package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where each dragged creature ends up: on the squares the walk left behind, the last first, or else on the free square
// around the walk's end nearest it, each within 5 feet of the end, in the order the creatures are listed; and when one
// has nowhere to go, the grappler walks there only by letting go. The fighter on 5,5 holding a goblin warrior on 5,4.

private val PLAYER = ActorId.PLAYER

/** The corridor the fighter walks south along: walls on columns 4 and 6, rows 5 to 9, and on [more]. */
private fun aCorridor(vararg more: Square) = walledOn(
    *(5..9).flatMap { y -> listOf(Square(4, y), Square(6, y)) }.toTypedArray(), *more,
)

private val TWO_HELD = theFighterHolding(aHeldGoblin(GOBLIN_2) to Square(6, 4))

class DragPlacementTest {
    @Test
    fun `of two goblins dragged one step back, the second goes beside the end nearest where it stood`() {
        // Given
        val expected = aWalk(10, Square(5, 6), dragged = listOf(draggedTo(GOBLIN, 5, 5), draggedTo(GOBLIN_2, 6, 5)))

        // When
        val actual = TWO_HELD.walkTo(Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins dragged two squares, the first takes the last square crossed and the second one beside it`() {
        // Given
        val expected = aWalk(
            20, Square(4, 6), Square(4, 7), dragged = listOf(draggedTo(GOBLIN, 4, 6), draggedTo(GOBLIN_2, 5, 6)),
        )

        // When
        val actual = TWO_HELD.walkTo(Square(4, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin listed first is placed first`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aHeldGoblin(GOBLIN_2) to Square(6, 4), aHeldGoblin() to Square(5, 4),
        )
        val expected = aWalk(
            20, Square(4, 6), Square(4, 7), dragged = listOf(draggedTo(GOBLIN_2, 4, 6), draggedTo(GOBLIN, 3, 6)),
        )

        // When
        val actual = fight.walkTo(Square(4, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblins are placed in the order they are listed, not their turns`() {
        // Given
        val combat = checkNotNull(TWO_HELD.combat)
        val fight = DndState(
            TWO_HELD.actors.values.toList(),
            combat = Combat(
                combat.encounter, listOf(GOBLIN_2, PLAYER, GOBLIN), 1, 1, combat.placement, combat.terrain,
                combat.options, null, 0, emptyMap(), null, emptyList(),
            ),
        )
        val expected = aWalk(
            20, Square(4, 6), Square(5, 7), dragged = listOf(draggedTo(GOBLIN, 4, 6), draggedTo(GOBLIN_2, 5, 6)),
        )

        // When
        val actual = fight.walkTo(Square(5, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held to the west is dragged onto the square crossed`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aHeldGoblin() to Square(4, 5))
        val expected = aWalk(20, Square(6, 4), Square(7, 5), dragged = listOf(draggedTo(GOBLIN, 6, 4)))

        // When
        val actual = fight.walkTo(Square(7, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with an ally on the square crossed, the goblin goes to the first free square beside the end`() {
        // Given
        val fight = theFighterHolding(anAlly() to Square(5, 7))
        val expected = aWalk(30, Square(4, 6), Square(5, 7), Square(6, 8), dragged = listOf(draggedTo(GOBLIN, 6, 7)))

        // When
        val actual = fight.walkTo(Square(6, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `down a corridor past an ally, the goblin goes on beyond the end`() {
        // Given
        val fight = theFighterHolding(anAlly() to Square(5, 7), terrain = aCorridor())
        val expected = aWalk(30, Square(5, 6), Square(5, 7), Square(5, 8), dragged = listOf(draggedTo(GOBLIN, 5, 9)))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin on the square crossed takes no room, so the dragged goblin is put there`() {
        // Given
        val fight = theFighterHolding(
            aGoblin(GOBLIN_2, hp = 0) to Square(5, 7),
            terrain = walledOn(Square(4, 6), Square(4, 7), Square(6, 6), Square(6, 7)),
        )
        val expected = aWalk(30, Square(5, 6), Square(5, 7), Square(5, 8), dragged = listOf(draggedTo(GOBLIN, 5, 7)))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `down a dead end past an ally, the goblin has no room, so the fighter lets go`() {
        // Given
        val fight = theFighterHolding(anAlly() to Square(5, 7), terrain = aCorridor(Square(5, 9)))
        val expected = aWalk(15, Square(5, 6), Square(5, 7), Square(5, 8))

        // When
        val actual = fight.walkTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of the free squares beside the end as near as each other, the second goblin takes the one in the row above`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aHeldGoblin() to Square(5, 4), aHeldGoblin(GOBLIN_2) to Square(4, 4),
        )
        val expected = aWalk(
            20, Square(6, 6), Square(7, 7), dragged = listOf(draggedTo(GOBLIN, 6, 6), draggedTo(GOBLIN_2, 7, 6)),
        )

        // When
        val actual = fight.walkTo(Square(7, 7))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dragged goblin already beside the end stays on its own square`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aHeldGoblin() to Square(5, 4), aHeldGoblin(GOBLIN_2) to Square(4, 5),
        )
        val expected = aWalk(10, Square(5, 6), dragged = listOf(draggedTo(GOBLIN, 5, 5), draggedTo(GOBLIN_2, 4, 5)))

        // When
        val actual = fight.walkTo(Square(5, 6))

        // Then
        assertEquals(expected, actual)
    }
}
