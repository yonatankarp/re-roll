package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Parry that strikes back once it turns a hit into a miss, as the SRD pirate captain's Riposte (the
// riposting duelist, SaveReactionFixture): +3 to its Armor Class of 12 against a melee attack, then its Claw (monster:0,
// 5 feet) at the attacker. The fighter (longsword +5) on 5,5 and the duelist beside it on 5,4; or the lunging hunter
// (Claw +4, 10 feet) 10 feet from the duelist or beside it.

private val DUELIST = ActorId("duelist")
private val PLAYER = ActorId.PLAYER
private val HUNTER = ActorId("hunter")
private val CLAW = KnownAction.Id.Printed(0)

private val ITS_CLAW_BACK: Next<DndFrame, DndResume> = Next.Run(DndFrame.AttackRoll(DUELIST, CLAW, PLAYER))

private fun aFight(): DndState =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), fighter(DUELIST, Actor.Side.Enemy, hp = 30, statBlock = A_RIPOSTING_DUELIST) to Square(5, 4))

private fun DndState.swing(natural: Int) =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, DUELIST), this, ScriptedDice(listOf(natural)))

class RiposteTest {
    @Test
    fun `a longsword hit the riposte turns into a miss is answered by the duelist's claw at the fighter, last`() {
        // Given: 9 + 5 = 14, short of 12 + 3
        val expected = ITS_CLAW_BACK

        // When
        val actual = aFight().swing(9).next.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a longsword hit the riposte does not turn is answered by nothing`() {
        // Given: 11 + 5 = 16, past 12 + 3
        val expected = false

        // When
        val actual = ITS_CLAW_BACK in aFight().swing(11).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss by a claw from 10 feet off, past the duelist's own reach, is answered by nothing`() {
        // Given: 9 + 4 = 13 on the hunter's Claw, short of 12 + 3
        val expected = false

        // When
        val fight = anArena(
            fighter(HUNTER, Actor.Side.Enemy, hp = 30, statBlock = A_LUNGING_HUNTER) to Square(5, 2),
            fighter(DUELIST, Actor.Side.Enemy, hp = 30, statBlock = A_RIPOSTING_DUELIST) to Square(5, 4),
        )
        val next = ARENA_RULES.runFrame(DndFrame.AttackRoll(HUNTER, CLAW, DUELIST), fight, ScriptedDice(listOf(9))).next
        val actual = Next.Run(DndFrame.AttackRoll(DUELIST, CLAW, HUNTER)) in next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss by the same claw from beside it is answered by the duelist's claw`() {
        // Given
        val expected = true

        // When
        val fight = anArena(
            fighter(HUNTER, Actor.Side.Enemy, hp = 30, statBlock = A_LUNGING_HUNTER) to Square(5, 3),
            fighter(DUELIST, Actor.Side.Enemy, hp = 30, statBlock = A_RIPOSTING_DUELIST) to Square(5, 4),
        )
        val next = ARENA_RULES.runFrame(DndFrame.AttackRoll(HUNTER, CLAW, DUELIST), fight, ScriptedDice(listOf(9))).next
        val actual = Next.Run(DndFrame.AttackRoll(DUELIST, CLAW, HUNTER)) in next

        // Then
        assertEquals(expected, actual)
    }
}
