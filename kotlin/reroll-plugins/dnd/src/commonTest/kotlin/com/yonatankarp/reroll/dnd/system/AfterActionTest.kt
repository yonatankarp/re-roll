package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// After an action the turn goes on while there is something left to do: an action left with something to spend it
// on, or somewhere to move. A creature down or Incapacitated, or with nothing left, ends it. The wizard on 5,5 and a
// goblin warrior beside it on 5,4, the wizard's turn first unless the test says otherwise.

private val PLAYER = ActorId.PLAYER
private val BOTH_SPENT = Actor.Budget(action = false, bonusAction = false, reaction = true)

private fun theWizard(budget: Actor.Budget = Actor.Budget.Whole, vararg conditions: Condition, hp: Int? = null) =
    thePlayer(SRD_WIZARD, effects = conditions.map { given(it, by = GOBLIN) }, hp = hp).copy(budget = budget)

private fun DndState.afterActionOf(actor: ActorId) = ARENA_RULES.runFrame(DndFrame.AfterAction(actor), this, noDice()).events

private val GOES_ON = emptyList<Occurrence<DndEvent>>()
private val ENDS = listOf(Occurrence.Own(DndEvent.TurnAdvanced))

class AfterActionTest {
    @Test
    fun `with its action spent the wizard goes on while it can move`() {
        // Given
        val fight = anArena(theWizard(ACTION_SPENT) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent and held in place the wizard's turn ends`() {
        // Given
        val fight = anArena(theWizard(ACTION_SPENT, Condition.Grappled) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent and its whole speed moved the wizard's turn ends`() {
        // Given
        val fight = anArena(theWizard(ACTION_SPENT) to Square(5, 5), aGoblin() to Square(5, 4))
            .standing(PLAYER, Square(5, 5), moved = 30)
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `held in place with its action left the wizard goes on`() {
        // Given
        val fight = anArena(theWizard(Actor.Budget.Whole, Condition.Grappled) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action left goes on even with no foe in reach or range`() {
        // Given
        val fight = anArena(theWizard(Actor.Budget.Whole, Condition.Grappled) to Square(0, 0), aGoblin() to Square(29, 29))
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that prints no action, held in place, goes on with its action left, to dodge or escape`() {
        // Given: a giant fly, which prints no action
        val fly = aGoblin(ActorId("fly"), effects = listOf(given(Condition.Grappled, by = PLAYER)), statBlock = GIANT_FLY)
        val fight = anArena(fly to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(ActorId("fly"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature that prints no action and cannot move goes on with its action left, to dodge`() {
        // Given: a giant fly, which prints no action
        val stopped = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), PLAYER, ActiveEffect.What.Changes(Modifier.CannotMove), ActiveEffect.Lasts.UntilEnded,
        )
        val fly = aGoblin(ActorId("fly"), effects = listOf(stopped), statBlock = GIANT_FLY)
        val fight = anArena(fly to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = GOES_ON

        // When
        val actual = fight.afterActionOf(ActorId("fly"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned wizard's turn ends`() {
        // Given
        val fight = anArena(theWizard(Actor.Budget.Whole, Condition.Stunned) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard at 0 hit points has its turn end`() {
        // Given
        val fight = anArena(theWizard(Actor.Budget.Whole, hp = 0) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held in place with its action and bonus action spent ends its turn`() {
        // Given
        val held = aGoblin(effects = listOf(given(Condition.Grappled, by = PLAYER))).copy(budget = BOTH_SPENT)
        val fight = anArena(held to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief held in place with its action spent ends its turn`() {
        // Given
        val chief = fighter(REARGUARD_CHIEF, Actor.Side.Enemy, hp = 15, effects = listOf(given(Condition.Grappled, by = PLAYER)), statBlock = GOBLIN_CHIEF)
            .copy(budget = ACTION_SPENT)
        val fight = anArena(chief to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(REARGUARD_CHIEF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is whoever's turn it is that ends`() {
        // Given: the goblin's turn, with the wizard held after a reaction
        val fight = anArena(aGoblin() to Square(5, 4), theWizard(ACTION_SPENT, Condition.Grappled) to Square(5, 5))
        val expected = ENDS

        // When
        val actual = fight.afterActionOf(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
