package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// "Another creature" (notSelf on an ally targeting): the user is never among the creatures reached, whether by a
// feature's reach or by a spell on other allies, and every other creature in range still is. Without it, the user
// stays reachable, as Lay on Hands' and Preserve Life's wording allows. The cleric pregen on 5,5 (17 Hit Points at
// level 2), allies beside it and a goblin on 5,3.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("a1")
private val SECOND = ActorId("a2")
private val THIRD = ActorId("a3")

private fun theClericWith(vararg allies: Pair<com.yonatankarp.reroll.dnd.state.Actor, Square>, hp: Int? = null): DndState =
    anArena(theClericAt(2, hp = hp) to Square(5, 5), *allies, aGoblin() to Square(5, 3))

private fun DndState.alliesReachedBy(feet: Int, notSelf: Boolean) =
    alliesReached(actors.getValue(PLAYER), feet, notSelf).map { it.id }

private fun DndState.otherAlliesInReach(side: Spell.Side) =
    inReach(actors.getValue(PLAYER), 30, side, ARENA_RULEBOOK).map { it.id }

class NotSelfReachTest {
    @Test
    fun `allies reached without notSelf include the user`() {
        // Given
        val fight = theClericWith(anAlly() to Square(6, 5))
        val expected = listOf(PLAYER, ALLY)

        // When
        val actual = fight.alliesReachedBy(30, notSelf = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `allies reached with notSelf leave the user out`() {
        // Given
        val fight = theClericWith(anAlly() to Square(6, 5))
        val expected = listOf(ALLY)

        // When
        val actual = fight.alliesReachedBy(30, notSelf = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with notSelf and no one else in reach no ally is reached`() {
        // Given
        val fight = theClericWith(anAlly() to Square(12, 5))
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.alliesReachedBy(30, notSelf = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell on other allies reaches every ally in range but the caster`() {
        // Given
        val fight = theClericWith(
            anAlly(FIRST) to Square(6, 5), anAlly(SECOND) to Square(7, 5), anAlly(THIRD) to Square(5, 6),
        )
        val expected = listOf(FIRST, SECOND, THIRD)

        // When
        val actual = fight.otherAlliesInReach(Spell.Side.OtherAllies)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell on allies still reaches the caster`() {
        // Given
        val fight = theClericWith(
            anAlly(FIRST) to Square(6, 5), anAlly(SECOND) to Square(7, 5), anAlly(THIRD) to Square(5, 6),
        )
        val expected = listOf(PLAYER, FIRST, SECOND, THIRD)

        // When
        val actual = fight.otherAlliesInReach(Spell.Side.Allies)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `bloodied allies with notSelf leave a bloodied user out`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), hp = 5)
        val cleric = fight.actors.getValue(PLAYER)
        val expected = listOf(listOf(ALLY), listOf(PLAYER, ALLY))

        // When
        val actual = listOf(true, false).map {
            fight.bloodiedReached(cleric, Feature.Activation.Reach.BloodiedAllies(30, 20, notSelf = it), ARENA_RULEBOOK).map { a -> a.id }
        }

        // Then
        assertEquals(expected, actual)
    }
}
