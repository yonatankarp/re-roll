package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.after
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// What Hollis Brand's turn at the roadside has left, as the head of the turn shows it while Hollis is asked about it.

/** The turn's head on the roadside board in [state] while [resume] asks Hollis, offering [options]. */
private fun theTurnWhile(resume: DndResume, options: List<Option>, state: DndState = THE_ROADSIDE): Combat.Turn? =
    THE_VIEW.combat(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", ActorId.PLAYER, "Asked", options, resume)), state)?.turn

private val PASSING = TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass))

private fun marks(action: Boolean, bonusAction: Boolean, reaction: Boolean) = listOf(
    Combat.Turn.Mark("Action", action), Combat.Turn.Mark("Bonus action", bonusAction), Combat.Turn.Mark("Reaction", reaction),
)

class TurnHeadTest {
    @Test
    fun `a turn begun has its action, bonus action, reaction and all its 30 feet of movement to spend`() {
        // Given
        val expected = Combat.Turn(marks(action = false, bonusAction = false, reaction = false), Combat.Turn.Movement(1f, "30 of 30 ft left"))

        // When
        val actual = theTurnWhile(PASSING, PASSING.choices.map { it.option })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each part of the turn spent is marked spent, the rest not`() {
        // Given
        val spent = THE_ROADSIDE.after(
            listOf(Actor.Budget.Part.Action, Actor.Budget.Part.Reaction).map { Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, it)) },
        )
        val expected = marks(action = true, bonusAction = false, reaction = true)

        // When
        val actual = theTurnWhile(PASSING, PASSING.choices.map { it.option }, spent)?.marks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, the turn's head still shows`() {
        // Given
        val walking = MoveTo(ActorId.PLAYER, emptyList())
        val expected = marks(action = false, bonusAction = false, reaction = false)

        // When
        val actual = theTurnWhile(walking, walking.options)?.marks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked whether to swap initiative, no turn's head shows`() {
        // Given
        val swap = InitiativeSwap(ActorId.PLAYER, listOf(ActorId("companion-1")))
        val expected = null

        // When
        val actual = theTurnWhile(swap, swap.options)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once hollis has walked 10 feet, 20 of its 30 feet are left`() {
        // Given
        val expected = Combat.Turn.Movement(2f / 3, "20 of 30 ft left")

        // When
        val actual = theTurnWhile(PASSING, PASSING.choices.map { it.option }, IN_THE_OPEN.after(listOf(walkedTen)))?.movement

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once hollis has dashed and walked 10 feet, 50 of the turn's 60 feet are left`() {
        // Given
        val dashed = Occurrence.Own(DndEvent.EffectAdded(ActorId.PLAYER, anEffect("tactic:dash", ActiveEffect.What.Took(Tactic.Dash))))
        val expected = Combat.Turn.Movement(5f / 6, "50 of 60 ft left")

        // When
        val actual = theTurnWhile(PASSING, PASSING.choices.map { it.option }, IN_THE_OPEN.after(listOf(dashed, walkedTen)))?.movement

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hollis held in place has no movement to show`() {
        // Given
        val grappled = Occurrence.Own(DndEvent.EffectAdded(ActorId.PLAYER, anEffect("test", ActiveEffect.What.Has(Condition.Grappled))))
        val expected = null

        // When
        val actual = theTurnWhile(PASSING, PASSING.choices.map { it.option }, IN_THE_OPEN.after(listOf(grappled)))?.movement

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** Hollis on 0,0 of open ground, a goblin warrior far off on 5,5. */
        val IN_THE_OPEN = aFightOn(openGround(6, 6), HOLLIS to Square(0, 0), aGoblin() to Square(5, 5))

        /** Hollis walking 10 feet, to 2,0. */
        val walkedTen = Occurrence.Own(DndEvent.Moved(ActorId.PLAYER, Square(2, 0), 10))
    }
}
