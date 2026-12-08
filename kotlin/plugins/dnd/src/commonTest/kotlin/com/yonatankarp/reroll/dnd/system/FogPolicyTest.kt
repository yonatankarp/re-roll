package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The rules' policy in fog: a party member that sees no foe goes looking for one, along the shortest walk to the
// nearest square the party doesn't see, as far as it can go this turn; the squares offered to move to come nearest the
// foes its side knows of first. The room, the fighter on 1,0, a goblin beyond the wall on 9,1.

private val PLAYER = ActorId.PLAYER

private fun theFighterAloneInTheCorner(): DndState =
    aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 1))

/** The first [count] squares offered to move to on the turn this fight is on, by id. */
private fun DndState.squaresOffered(count: Int): List<String> {
    val turn = requireNotNull(TACTIC_RULES.nextDecision(this))
    val moving = TACTIC_RULES.runFrame(turn.answered(MOVE_ANSWER), this, noDice())
    val asked = when (val next = moving.next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Moving ran ${next.frame}")
    }
    return asked.options.take(count).map { it.id.value }
}

class FogPolicyTest {
    @Test
    fun `the fighter seeing no goblin chooses to move`() {
        // Given
        val expected = MOVE_ANSWER

        // When
        val actual = theFighterAloneInTheCorner().policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seeing no goblin walks toward the room it hasn't seen`() {
        // Given
        val expected = Option.Id("7,2")

        // When
        val actual = theFighterAloneInTheCorner().policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter walks to the door on its way to the goblin`() {
        // Given
        val expected = Option.Id("3,3")

        // When
        val actual = theFighterAloneInTheCorner().unfogged().policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seeing a goblin through the door walks to it`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 0), aGoblin() to Square(9, 6))
        val expected = Option.Id("7,4")

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin knows where the fighter is, seen or not`() {
        // Given
        val fight = aFoggedFight(aGoblin() to Square(9, 1), thePlayer(SRD_FIGHTER) to Square(1, 0))
        val expected = Option.Id("8,3")

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `knowing no goblin, the fighter is offered the cheapest squares first`() {
        // Given
        val expected = listOf("0,0", "0,1", "1,1", "2,0")

        // When
        val actual = theFighterAloneInTheCorner().squaresOffered(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog the fighter is offered the squares nearest the goblin first`() {
        // Given
        val expected = listOf("7,2", "7,3", "6,3", "7,4")

        // When
        val actual = theFighterAloneInTheCorner().unfogged().squaresOffered(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin is offered the squares nearest the fighter first, seen or not`() {
        // Given
        val fight = aFoggedFight(aGoblin() to Square(9, 1), thePlayer(SRD_FIGHTER) to Square(1, 0))
        val expected = listOf("3,0", "3,1", "3,2", "4,1")

        // When
        val actual = fight.squaresOffered(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seeing no goblin in the dark room walks into the darkness to look`() {
        // Given
        val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to Square(1, 1), aGoblin() to Square(1, 6), rows = THE_DARK_ROOM)
        val expected = Option.Id("0,5") to listOf("0,0", "0,1", "0,2", "1,0")

        // When
        val actual = fight.policyMove() to fight.squaresOffered(4)

        // Then
        assertEquals(expected, actual)
    }
}
