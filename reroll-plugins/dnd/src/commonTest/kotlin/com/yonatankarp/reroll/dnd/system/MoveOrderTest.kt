package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// The order the squares to move to are offered in: beside the nearest standing foe in the Initiative order first,
// then the cheapest. The fighter's turn on a field of 10 by 9, on 4,7, a goblin in each far corner (0,0 and 9,0).

private val PLAYER = ActorId.PLAYER

/** The squares the fighter is offered to move to, the first twelve and the last three, and how many there are. */
private fun DndState.offeredSquares(): List<String> {
    val moving = THE_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Move(30)), this, noDice())
    val asked = when (val next = moving.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Moving ran ${next.frame}")
    }
    val squares = asked.options.map { it.id.value }
    return squares.take(12) + squares.takeLast(3) + "${squares.size}"
}

private val BESIDE_THE_CORNER_GOBLINS =
    listOf("0,1", "1,1", "8,1", "9,1", "0,2", "1,2", "2,2", "7,2", "8,2", "9,2", "2,1", "7,1", "8,8", "9,8", "stay")

class MoveOrderTest {
    @Test
    fun `the squares beside the goblins in the corners come first`() {
        // Given
        val expected = BESIDE_THE_CORNER_GOBLINS + "80"

        // When
        val actual = aField().offeredSquares()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no square stands 0 feet from every square, so the cheapest come first`() {
        // Given
        val fight = aField().withoutSquare(ROADSIDE_GOBLIN_1)
        val expected = listOf(
            "3,6", "3,7", "3,8", "4,6", "4,8", "5,6", "5,7", "5,8", "2,5", "2,6", "2,7", "3,5", "8,1", "9,1", "stay", "80",
        )

        // When
        val actual = fight.offeredSquares()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin outside the initiative order draws no squares to it`() {
        // Given
        val fight = aField().withOutsider(goblin(ActorId("monster:9")), Square(4, 4))
        val expected = BESIDE_THE_CORNER_GOBLINS + "79"

        // When
        val actual = fight.offeredSquares()

        // Then
        assertEquals(expected, actual)
    }
}
