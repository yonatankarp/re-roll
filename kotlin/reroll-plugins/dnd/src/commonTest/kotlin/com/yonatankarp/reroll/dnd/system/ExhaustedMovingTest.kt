package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Each level of Exhaustion takes 5 feet from a creature's speed, character or monster: it moves, stands up and dashes
// that much less. A creature on 5,5 or 5,4 of open ground with a foe far off on 15,15, or a goblin warrior beside the
// fighter, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }
private val MOVING = setOf(moveOption(0).id, standUpOption().id, dashOption().id)

/** What the turn offers to move with: Move, Stand up and Dash, in the order offered. */
private fun DndState.movingOffered(): List<Option> = offeredTurn().filter { it.id in MOVING }

private fun alone(player: Actor) = anArena(player to Square(5, 5), aGoblin() to Square(15, 15))

class ExhaustedMovingTest {
    @Test
    fun `a fighter at two levels of exhaustion moves and dashes 20 feet`() {
        // Given
        val fight = alone(thePlayer(SRD_FIGHTER, exhaustion = 2))
        val expected = listOf(moveOption(20), dashOption(20))

        // When
        val actual = fight.movingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at five levels of exhaustion has 5 feet to move and to dash`() {
        // Given
        val fight = alone(thePlayer(SRD_FIGHTER, exhaustion = 5))
        val expected = listOf(moveOption(5), dashOption(5))

        // When
        val actual = fight.movingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at two levels of exhaustion reaches no farther than 20 feet`() {
        // Given
        val fight = alone(thePlayer(SRD_FIGHTER, exhaustion = 2))
        val expected = 20

        // When
        val actual = fight.actors.getValue(PLAYER).squaresToMove(fight, SRD_RULEBOOK).maxOf { it.reach.feet }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at two levels of exhaustion that dashed has 40 feet to move`() {
        // Given
        val dashed = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dash, by = PLAYER)), exhaustion = 2)
            .copy(budget = ACTION_SPENT)
        val expected = listOf(moveOption(40))

        // When
        val actual = alone(dashed).movingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone wizard at two levels of exhaustion stands up for half its lowered speed`() {
        // Given
        val prone = thePlayer(SRD_WIZARD, effects = listOf(given(Condition.Prone, by = GOBLIN)), exhaustion = 2)
        val expected = listOf(moveOption(20), standUpOption(10), dashOption(20))

        // When
        val actual = alone(prone).movingOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at one level of exhaustion moves and dashes 25 feet`() {
        // Given
        val fight = anArena(aGoblin(exhaustion = 1) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(25) + BONUS_DISENGAGE_OPTION + dashOption(25) + DODGE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed goblin at one level of exhaustion loses both, moving and dashing 15 feet`() {
        // Given
        val fight = anArena(
            aGoblin(effects = listOf(slowedBy(PLAYER)), exhaustion = 1) to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(5, 5),
        )
        val expected = AT_THE_FIGHTER + moveOption(15) + BONUS_DISENGAGE_OPTION + dashOption(15) + DODGE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
