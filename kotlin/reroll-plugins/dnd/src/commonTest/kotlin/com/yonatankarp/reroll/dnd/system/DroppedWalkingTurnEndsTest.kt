package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature dropped by an Opportunity Attack as it walks on its own turn can do nothing more with that turn, so the
// turn ends there. A goblin warrior on 5,4 with 1 Hit Point walks away from the cleric on 5,5 on its turn, the cleric's
// mace hitting it (15 to hit, 3 damage), while a second goblin far off keeps the fight going.

private val PLAYER = ActorId.PLAYER

/** This fight once [first] and every frame it gives have run on dice showing [faces] in turn, depth first. */
private fun DndState.afterRunning(first: DndFrame, vararg faces: Int): DndState {
    val dice = ScriptedDice(faces.toList())
    var now = this
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val result = TACTIC_RULES.runFrame(frames.removeFirst(), now, dice)
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> error("Asked ${next.decision.id} while the walk played out")
            }
        }
    }
    return now
}

class DroppedWalkingTurnEndsTest {
    @Test
    fun `a goblin dropped walking away on its turn ends it, so the next decision is the cleric's turn and never its death save`() {
        // Given
        val fight = anArena(
            aGoblin(hp = 1) to Square(5, 4), thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin(GOBLIN_2) to Square(25, 25),
        )
        val expected = PLAYER to true

        // When
        val after = fight.afterRunning(DndFrame.Move(GOBLIN, Square(5, 2)), 15, 3)
        val next = checkNotNull(TACTIC_RULES.nextDecision(after))
        // A dying monster's death save offers only the roll, which its policy never chooses.
        val actual = next.actor to next.accepts(TACTIC_RULES.policy(next, after, noDice()))

        // Then
        assertEquals(expected, actual)
    }
}
