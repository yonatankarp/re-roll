package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A chain leaps from its first target, so a foe behind Total Cover from that target is not caught, though the
// monster itself has a clear path to it. The chainer on 3,0 above a wall down column 3 (rows 4 to 8); the fighter,
// its first target, on 1,6 west of the wall, an ally 20 feet east of the fighter on 5,6. The chainer sees both past
// the wall's top.

private val CHAINER = ActorId("chainer")

private val WALLED = listOf(
    "........",
    "........",
    "........",
    "........",
    "...#....",
    "...#....",
    "...#....",
    "...#....",
    "...#....",
    "........",
)

private val OPEN = WALLED.map { it.replace('#', '.') }

// A Dexterity save within 60 feet at up to three foes, the others within 30 feet of the first.
private val A_LONG_CHAIN = Monster.SaveAction(
    "Long Chain", 60,
    Monster.Save(Ability.Dexterity, Dc.of(13), listOf(printed("2d6", null, DamageType.Lightning)), halved = true),
    count = 3, within = 30,
)

private fun theChainOn(rows: List<String>): DndState = anArena(
    fighter(CHAINER, Actor.Side.Enemy, hp = 30, statBlock = A_CHAINER) to Square(3, 0),
    thePlayer(SRD_FIGHTER) to Square(1, 6),
    anAlly(ALLY) to Square(5, 6),
    terrain = terrainOf(rows),
)

private fun DndState.othersCaught(): List<ActorId> =
    actors.getValue(CHAINER).othersSaving(A_LONG_CHAIN, 1, ActorId.PLAYER, this, ARENA_RULEBOOK)

class ChainLeapCoverTest {
    @Test
    fun `a chain leaps from its first target to a foe in the open from it`() {
        // Given
        val expected = listOf(ALLY)

        // When
        val actual = theChainOn(OPEN).othersCaught()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chain does not leap to a foe behind Total Cover from its first target, though the monster sees it`() {
        // Given
        val expected = emptyList<ActorId>()

        // When
        val actual = theChainOn(WALLED).othersCaught()

        // Then
        assertEquals(expected, actual)
    }
}
