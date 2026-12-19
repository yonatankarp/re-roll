package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The ape's Rock (Recharge 6): +5 to hit, range 25/50 feet, 2d6 + 3 Bludgeoning. Throwing it spends its use, and it is
// thrown once, whatever the ape's Multiattack; spent, it is not offered, and the ape rolls a d6 as its turn ends, which
// gives it back on a 6. The ape (19 Hit Points) on 5,1, its turn, and the fighter (Armor Class 19) 20 feet south on 5,5.

private val APE = ActorId("ape")
private val PLAYER = ActorId.PLAYER
private val ROCK = KnownAction.Id.Printed(1)
private val THE_ROCKS_USE = Actor.Resource.of("recharge:rock")
private val ROCK_AT_THE_FIGHTER = Option.Id("monster:1|player")

private fun theApeFacingTheFighter(rockSpent: Boolean = false): DndState {
    val ape = fighter(APE, Actor.Side.Enemy, hp = 19, statBlock = requireNotNull(ContentId.parse("srd52:monster/ape")))
    val spent = if (rockSpent) Actor.Spent(mapOf(THE_ROCKS_USE to 1)) else Actor.Spent.Nothing
    return anArena(ape.copy(spent = spent) to Square(5, 1), thePlayer(SRD_FIGHTER) to Square(5, 5))
}

private val THE_TURN_PASSES: Occurrence<DndEvent> = Occurrence.Own(DndEvent.TurnAdvanced)

class MonsterRechargeTest {
    @Test
    fun `the ape throws its rock once, spending its use after its action`() {
        // Given
        val fight = theApeFacingTheFighter()
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(APE, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.ResourceSpent(APE, THE_ROCKS_USE, 1)),
            reported(APE, ROCK, 15, 20, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 10, false, false, DamageType.Bludgeoning)),
        )

        // When
        val actual = fight.played(requireNotNull(ARENA_RULES.nextDecision(fight)).answered(ROCK_AT_THE_FIGHTER), 15, 3, 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ape with its rock spent is offered no rock`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(theApeFacingTheFighter(rockSpent = true))).options
            .map { it.id.value }.filter { it.startsWith("monster:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent rock comes back on a 6 as the ape's turn ends`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.ResourceRestored(APE, THE_ROCKS_USE, DndEvent.ResourceRestored.Restoring.All)),
            THE_TURN_PASSES,
        )

        // When
        val actual = theApeFacingTheFighter(rockSpent = true).played(DndFrame.EndTurn, 6).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent rock stays spent on a 5`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to emptyList<Int>()

        // When
        val dice = ScriptedDice(listOf(5))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, theApeFacingTheFighter(rockSpent = true), dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent rock rolls nothing as the fighter's turn ends`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(6)

        // When
        val dice = ScriptedDice(listOf(6))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, theApeFacingTheFighter(rockSpent = true).atTurnOf(PLAYER), dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unspent rock rolls nothing as the ape's turn ends`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(5)

        // When
        val dice = ScriptedDice(listOf(5))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, theApeFacingTheFighter(), dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
