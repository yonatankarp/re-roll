package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// After an action the turn also goes on while the creature has its Bonus Action and a tactic it may take with it now, as
// a goblin's Nimble Escape, and while a Dash leaves it somewhere to move. A goblin warrior on 5,4 held in place by the
// fighter beside it on 5,5, its turn, unless the test says otherwise.

private val PLAYER = ActorId.PLAYER
private val GOES_ON = emptyList<Occurrence<DndEvent>>()
private val ENDS = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

private fun DndState.afterActionOf(actor: ActorId) =
    TACTIC_RULES.runFrame(DndFrame.AfterAction(actor), this, noDice()).events

private fun held(goblin: Actor, budget: Actor.Budget = ACTION_SPENT, vararg more: Condition) =
    goblin.copy(budget = budget, effects = (listOf(Condition.Grappled) + more).map { given(it, by = PLAYER) })

private fun aGoblinTurn(goblin: Actor) = anArena(goblin to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))

class AfterTacticsTest {
    @Test
    fun `a goblin held in place with its bonus action left goes on, for nimble escape`() {
        // Given
        val expected = GOES_ON

        // When
        val actual = aGoblinTurn(held(aGoblin())).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that already disengaged, with nothing left its bonus action allows, ends its turn`() {
        // Given
        val disengaged = held(aGoblin()).let { it.copy(effects = it.effects + tookThe(Tactic.Disengage, by = GOBLIN)) }
        val expected = ENDS

        // When
        val actual = aGoblinTurn(disengaged).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place with its bonus action spent ends its turn`() {
        // Given
        val expected = ENDS

        // When
        val actual = aGoblinTurn(held(aGoblin(), ACTION_AND_BONUS_ACTION_SPENT)).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin ends its turn whatever its bonus action allows`() {
        // Given
        val expected = ENDS

        // When
        val actual = aGoblinTurn(held(aGoblin(), ACTION_SPENT, Condition.Stunned)).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points ends its turn whatever its bonus action allows`() {
        // Given
        val expected = ENDS

        // When
        val actual = aGoblinTurn(aGoblin(hp = 0).copy(budget = ACTION_SPENT)).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief held in place, with no nimble escape, ends its turn`() {
        // Given
        val expected = ENDS

        // When
        val actual = aGoblinTurn(held(aGoblin(statBlock = GOBLIN_CHIEF))).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place that may dodge with its bonus action goes on`() {
        // Given
        val expected = GOES_ON

        // When
        val actual = aGoblinTurn(held(aSwiftGoblin())).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place that may dash or dodge with its bonus action, having dodged, ends its turn`() {
        // Given
        val dodged = held(aSwiftGoblin()).let { it.copy(effects = it.effects + tookThe(Tactic.Dodge, by = GOBLIN)) }
        val expected = ENDS

        // When
        val actual = aGoblinTurn(dodged).afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter that dashed and moved its speed once goes on`() {
        // Given
        val dashed = thePlayer(SRD_FIGHTER, effects = listOf(tookThe(Tactic.Dash, by = PLAYER)))
            .copy(budget = ACTION_AND_BONUS_ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(5, 5), moved = 30)
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter that dashed but is held in place ends its turn`() {
        // Given
        val dashed = thePlayer(
            SRD_FIGHTER,
            effects = listOf(tookThe(Tactic.Dash, by = PLAYER), given(Condition.Grappled, by = GOBLIN)),
        ).copy(budget = ACTION_AND_BONUS_ACTION_SPENT)
        val fight = anArena(dashed to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
