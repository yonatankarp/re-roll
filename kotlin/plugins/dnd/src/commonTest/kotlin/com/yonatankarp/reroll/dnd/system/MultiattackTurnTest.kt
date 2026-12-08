package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// One attack chosen makes every attack its Multiattack does, all at the creature chosen, before the fight's end is
// asked and the turn goes on: the routine its Multiattack sentence prints for that attack, or its count of it.

private val PLAYER = ActorId.PLAYER
private val MONSTER = ActorId("m")

/** [statBlock] beside the fighter choosing its printed action at [place]: what is spent and what comes next. */
private fun theMonsterChoosing(statBlock: ContentId, place: Int): Pair<List<Occurrence<DndEvent>>, List<Next<DndFrame, DndResume>>> {
    val fight = anArena(aGoblin(MONSTER, hp = 200, statBlock = statBlock) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
    val choice = TurnChoice.Use(KnownAction.Id.Printed(place), PLAYER, TurnChoice.Use.Looks.HitPoints(12))
    val result = ARENA_RULES.runFrame(DndFrame.TakeAction(MONSTER, choice), fight, noDice())
    return result.events to result.next
}

/** The attacks [places] at the player, then the fight's end asked and the turn's going on. */
private fun attacks(vararg places: Int): Pair<List<Occurrence<DndEvent>>, List<Next<DndFrame, DndResume>>> =
    listOf(Occurrence.Own(DndEvent.BudgetSpent(MONSTER, Actor.Budget.Part.Action))) to
        places.map { Next.Run(DndFrame.AttackRoll(MONSTER, KnownAction.Id.Printed(it), PLAYER)) } +
        Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(MONSTER))

class MultiattackTurnTest {
    @Test
    fun `the xorn's bite makes its bite and three claws`() {
        // Given
        val expected = attacks(0, 1, 1, 1)

        // When
        val actual = theMonsterChoosing(XORN, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the xorn's claw makes the same routine, the bite first`() {
        // Given
        val expected = attacks(0, 1, 1, 1)

        // When
        val actual = theMonsterChoosing(XORN, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the guard captain's javelin is thrown twice`() {
        // Given
        val expected = attacks(0, 0)

        // When
        val actual = theMonsterChoosing(GUARD_CAPTAIN, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the guard captain's ranged javelin is thrown twice`() {
        // Given
        val expected = attacks(1, 1)

        // When
        val actual = theMonsterChoosing(GUARD_CAPTAIN, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the guard captain's longsword swings twice`() {
        // Given
        val expected = attacks(2, 2)

        // When
        val actual = theMonsterChoosing(GUARD_CAPTAIN, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack of two with no sentence makes its claw twice`() {
        // Given
        val expected = attacks(0, 0)

        // When
        val actual = theMonsterChoosing(APPARATUS, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no multiattack makes one attack`() {
        // Given
        val expected = attacks(0)

        // When
        val actual = theMonsterChoosing(GOBLIN_WARRIOR, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character makes one attack`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val choice = TurnChoice.Use(LONGSWORD, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = listOf(
            Next.Run(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN)), Next.Run(DndFrame.CheckCombatEnd),
            Next.Run(DndFrame.AfterAction(PLAYER)),
        )

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, choice), fight, noDice()).next

        // Then
        assertEquals(expected, actual)
    }
}
