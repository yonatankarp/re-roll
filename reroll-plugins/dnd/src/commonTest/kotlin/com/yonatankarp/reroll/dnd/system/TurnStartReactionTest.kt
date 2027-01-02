package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction set off by a creature starting its turn near it, as the SRD chain devil's Unnerving Gaze
// (the staring devil, SaveReactionFixture): a Wisdom save DC 15 at the fighter as its turn starts, the devil's turn
// passing to it in round 1. The devil on 5,1, a second on 7,1, the fighter on 5,3 (10 feet off), 5,7 (30 feet), 5,8
// (35 feet) or 5,9 (40 feet).

private val DEVIL = ActorId("devil")
private val OTHER_DEVIL = ActorId("other-devil")
private val PLAYER = ActorId.PLAYER

private fun aDevil(id: ActorId = DEVIL, budget: Actor.Budget = Actor.Budget.Whole) =
    fighter(id, Actor.Side.Enemy, hp = 30, budget = budget, statBlock = A_STARING_DEVIL)

/** The devil's turn, the fighter's next, with [devil] on 5,1 and [fighter] on [at]. */
private fun aFight(devil: Actor = aDevil(), fighter: Actor = thePlayer(SRD_FIGHTER), at: Square = Square(5, 3)): DndState =
    anArena(devil to Square(5, 1), fighter to at)

private fun DndState.passed(vararg faces: Int) = ARENA_RULES.runFrame(DndFrame.PassTurn, this, ScriptedDice(faces.toList()))

private fun gazedBy(devil: ActorId): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.BudgetSpent(devil, Actor.Budget.Part.Reaction, place = REACTION_PLACE))

private fun savesAgainst(devil: ActorId): Next<DndFrame, DndResume> =
    Next.Run(DndFrame.SavesAgainstAction(devil, REACTION_PLACE, emptyMap(), listOf(PLAYER), released = emptyList()))

private val NO_REACTION = Actor.Budget(action = true, bonusAction = true, reaction = false)

// The mark a success against the devil's gaze leaves.
private val IMMUNE = ActiveEffect(
    ActiveEffect.Source.ofPrinted(REACTION_PLACE), DEVIL, ActiveEffect.What.Changes(Modifier.ImmuneAfterSave(Modifier.ImmuneAfterSave.Of.Giver(REACTION_PLACE))),
    ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(24),
)

class TurnStartReactionTest {
    @Test
    fun `the fighter starting its turn 10 feet from the devil sets off its gaze, its reaction spent and the save to come`() {
        // Given
        val expected = gazedBy(DEVIL) to listOf(savesAgainst(DEVIL))

        // When
        val passed = aFight().passed()
        val actual = passed.events.last() to passed.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failed save against the gaze frightens the fighter until the end of the turn it is starting`() {
        // Given
        val expected = ActiveEffect.RunsOut(PLAYER, 1, atItsTurnEnd = true)

        // When
        val after = aFight().played(DndFrame.PassTurn, 2).state
        val actual = after.actors.getValue(PLAYER).effects.single { it.what == ActiveEffect.What.Has(Condition.Frightened) }.runsOut

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter saves against the devil's printed dc with its wisdom`() {
        // Given
        val bonus = thePlayer(SRD_FIGHTER).saveBonus(Ability.Wisdom, ARENA_RULEBOOK)
        val expected = true

        // When
        val events = aFight().played(DndFrame.PassTurn, 20).events
        val actual = Occurrence.Own(aSave(PLAYER, Ability.Wisdom, 15, 20, 20 + bonus)) in events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter starting its turn 40 feet off sets off no gaze`() {
        // Given
        val expected = false to emptyList<Next<DndFrame, DndResume>>()

        // When
        val passed = aFight(at = Square(5, 9)).passed()
        val actual = (gazedBy(DEVIL) in passed.events) to passed.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter starting its turn exactly 30 feet off sets off the gaze`() {
        // Given
        val expected = listOf(savesAgainst(DEVIL))

        // When
        val actual = aFight(at = Square(5, 7)).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter starting its turn 35 feet off sets off no gaze`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(at = Square(5, 8)).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a devil with its reaction spent does not gaze`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(aDevil(budget = NO_REACTION)).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a devil kept from taking reactions does not gaze`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(aDevil().takingNoReactions()).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded fighter, who cannot see the devil, sets off no gaze`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(fighter = thePlayer(SRD_FIGHTER, effects = listOf(conditioned(Condition.Blinded)))).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter, whom the devil cannot see, sets off no gaze`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(fighter = thePlayer(SRD_FIGHTER, effects = listOf(conditioned(Condition.Invisible)))).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter immune after saving against the gaze sets it off no more`() {
        // Given
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aFight(fighter = thePlayer(SRD_FIGHTER, effects = listOf(IMMUNE))).passed().next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two devils both gaze in the initiative order, every reaction spent before the saves`() {
        // Given
        val expected = listOf(gazedBy(DEVIL), gazedBy(OTHER_DEVIL)) to listOf(savesAgainst(DEVIL), savesAgainst(OTHER_DEVIL))

        // When
        val fight = anArena(
            aDevil() to Square(5, 1), aDevil(OTHER_DEVIL) to Square(7, 1), thePlayer(SRD_FIGHTER) to Square(5, 3), index = 1,
        )
        val passed = fight.passed()
        val actual = passed.events.takeLast(2) to passed.next

        // Then
        assertEquals(expected, actual)
    }
}
