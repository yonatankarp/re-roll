package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.A_FIGHT
import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.NO_WAY_OUT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Moving in a fight: Dara Wynn stepping out at the roadside, and the fighter dragging a goblin warrior it holds.

/** The fighter on 5,5 holding a goblin warrior on 5,4 in a grapple, on open ground of 10 by 10, its turn first. */
private val HOLDING_A_GOBLIN = DndState(
    listOf(
        fighter(ActorId.PLAYER),
        fighter(
            GOBLIN, Actor.Side.Enemy, hp = 10,
            effects = listOf(
                ActiveEffect(
                    ActiveEffect.Source.of("tactic:grapple"), ActorId.PLAYER, ActiveEffect.What.Has(Condition.Grappled),
                    ActiveEffect.Lasts.UntilEnded,
                ),
            ),
        ),
    ),
    combat = Combat(
        A_FIGHT, listOf(ActorId.PLAYER, GOBLIN), 0, 1,
        placed(10, 10, ActorId.PLAYER to Square(5, 5), GOBLIN to Square(5, 4)), openGround(10, 10), NO_WAY_OUT, null, 0,
        emptyMap(), null, emptyList(),
    ),
)

/** The square a step back from the goblin warrior, out of reach of where it is held. */
private const val STEP_BACK = "5,6"

class MoveChoicesTest {
    @Test
    fun `each square is named as on the map with the feet it takes and staying put comes last`() {
        // Given
        val (playing, turn) = atThePlayersFirstTurn(aRunAs(SRD_CLERIC), ROADSIDE_FIGHT, "replay-0")
        val expected = listOf(
            "8,3" to "I4 (30 ft)",
            "8,4" to "I5 (30 ft)",
            "8,5" to "I6 (30 ft)",
            "stay" to "Stay where you are",
        )

        // When
        val actual = playing.after(turn, "move").second.labels().let { it.take(3) + it.last() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk names the creature it drags along`() {
        // Given
        val playing = Playing(HOLDING_A_GOBLIN)
        val turn = playing.until(stop = ::thePlayersTurn)
        val expected = STEP_BACK to "F7 (10 ft, dragging Goblin Warrior)"

        // When
        val actual = playing.after(turn, "move").second.labels().single { (id, _) -> id == STEP_BACK }

        // Then
        assertEquals(expected, actual)
    }
}
