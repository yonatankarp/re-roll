package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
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
// thrown once, whatever the ape's Multiattack; spent, it is not offered, and the ape rolls a d6 at the start of each of
// its turns, which gives it back on a 6. The ape (19 Hit Points) on 5,1, its turn, and the fighter (Armor Class 19) 20
// feet south on 5,5, whose turn ending starts the ape's.

private val APE = ActorId("ape")
private val PLAYER = ActorId.PLAYER
private val ROCK = KnownAction.Id.Printed(1)
private val THE_ROCKS_USE = Actor.Resource.of("recharge:rock")
private val ROCK_AT_THE_FIGHTER = Option.Id("monster:1|player")

private fun theApeFacingTheFighter(rockSpent: Boolean = false, apeHp: Int = 19, fighter: Actor = thePlayer(SRD_FIGHTER)): DndState {
    val ape = fighter(APE, Actor.Side.Enemy, hp = apeHp, statBlock = requireNotNull(ContentId.parse("srd52:monster/ape")))
    val spent = if (rockSpent) Actor.Spent(mapOf(THE_ROCKS_USE to 1)) else Actor.Spent.Nothing
    return anArena(ape.copy(spent = spent) to Square(5, 1), fighter to Square(5, 5))
}

/** The fighter's turn ends on [faces], starting the ape's: the events and the faces left. */
private fun DndState.theFightersTurnEnds(vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return ARENA_RULES.runFrame(DndFrame.EndTurn, atTurnOf(PLAYER), dice).events to dice.left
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
    fun `a spent rock comes back on a 6 as the ape's turn starts`() {
        // Given
        val expected = listOf(
            THE_TURN_PASSES,
            Occurrence.Own(DndEvent.ResourceRestored(APE, THE_ROCKS_USE, DndEvent.ResourceRestored.Restoring.All)),
        ) to emptyList<Int>()

        // When
        val actual = theApeFacingTheFighter(rockSpent = true).theFightersTurnEnds(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent rock stays spent on a 5`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to emptyList<Int>()

        // When
        val actual = theApeFacingTheFighter(rockSpent = true).theFightersTurnEnds(5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spent rock rolls nothing as the ape's own turn ends`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(6)

        // When
        val dice = ScriptedDice(listOf(6))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, theApeFacingTheFighter(rockSpent = true), dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unspent rock rolls nothing as the ape's turn starts`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(5)

        // When
        val actual = theApeFacingTheFighter().theFightersTurnEnds(5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ape's d6 comes after the fighter's save again, the turn passing between them`() {
        // Given
        val laughing = thePlayer(SRD_FIGHTER).copy(effects = listOf(laughing(Condition.Prone, caster = APE)))
        val expected = listOf(
            Occurrence.Own(aSave(PLAYER, Ability.Wisdom, 13, 6, 7)),
            THE_TURN_PASSES,
        ) to emptyList<Int>()

        // When
        val actual = theApeFacingTheFighter(rockSpent = true, fighter = laughing).theFightersTurnEnds(6, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ape killed before its next turn rolls nothing for its spent rock`() {
        // Given
        val expected = listOf(THE_TURN_PASSES) to listOf(6)

        // When
        val actual = theApeFacingTheFighter(rockSpent = true, apeHp = 0).theFightersTurnEnds(6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stand-off ending the fight as the ape's turn would start rolls nothing for its spent rock`() {
        // Given
        val expected = Occurrence.Own(DndEvent.CombatEnded) to listOf(6)

        // When
        val dice = ScriptedDice(listOf(6))
        val tenthCalmRound = theApeFacingTheFighter(rockSpent = true).atTurnOf(PLAYER, round = 10)
        val actual = ARENA_RULES.runFrame(DndFrame.EndTurn, tenthCalmRound, dice).events.last() to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
