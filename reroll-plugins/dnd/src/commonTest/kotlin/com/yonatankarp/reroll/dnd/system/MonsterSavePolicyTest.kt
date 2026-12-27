package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a monster picks among its attacks and the saves its stat block forces, as SRD 5.2.1's Running a Monster says: an
// ability of limited use as quickly and as often as it can, Multiattack otherwise. The saver (SaverFixture) on 5,1, its
// turn: its two Claws (monster:0), its Lash it can use every turn (monster:1), its Spark that recharges (monster:2).

private val SAVER = ActorId("saver")

private fun theSaverWith(fighterAt: Square, sparkSpent: Boolean, vararg others: Pair<Actor, Square>): DndState {
    val spent = if (sparkSpent) Actor.Spent(mapOf(Actor.Resource.of(THE_SPARKS_USE.name) to 1)) else Actor.Spent.Nothing
    val saver = fighter(SAVER, Actor.Side.Enemy, hp = 30, statBlock = A_SAVER).copy(spent = spent)
    return anArena(saver to Square(5, 1), thePlayer(SRD_FIGHTER) to fighterAt, *others)
}

private fun DndState.chosen(): Option.Id = ARENA_RULES.policy(requireNotNull(ARENA_RULES.nextDecision(this)), this, noDice())

class MonsterSavePolicyTest {
    @Test
    fun `a save that recharges, recharged, comes before the multiattack beside the foe`() {
        // Given
        val expected = Option.Id("monster:2|player")

        // When
        val actual = theSaverWith(Square(5, 2), sparkSpent = false).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the recharging save spent the multiattack comes before a save it can use every turn`() {
        // Given
        val expected = Option.Id("monster:0|player")

        // When
        val actual = theSaverWith(Square(5, 2), sparkSpent = true).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no foe in reach of its claws the monster forces the save it can use every turn rather than move`() {
        // Given
        val expected = Option.Id("monster:1|player")

        // When
        val actual = theSaverWith(Square(5, 9), sparkSpent = true).chosen()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save that recharges goes to the foe with the fewest hit points, as an attack's does`() {
        // Given
        val expected = Option.Id("monster:2|ally")

        // When
        val actual = theSaverWith(Square(5, 2), sparkSpent = false, anAlly(hp = 5) to Square(8, 4)).chosen()

        // Then
        assertEquals(expected, actual)
    }
}
