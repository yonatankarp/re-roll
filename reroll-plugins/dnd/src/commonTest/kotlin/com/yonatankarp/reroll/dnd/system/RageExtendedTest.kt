package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Extending Rage with the Bonus Action: offered while the rage would end as this turn ends and the Bonus Action is
// left; taken, it spends that and extends the rage. A sensible barbarian extends it only with no attack to make, since
// an attack roll extends it as well. The barbarian on its turn in the third round, beside a goblin.

private val PLAYER = ActorId.PLAYER

private val EXTENDING = TurnChoice.Extend(PLAYER, RAGE.id, 0, "Rage")

private val EXTEND_OPTION = Option(Option.Id("extend:srd52:feature/rage:0|player"), "Extend Rage")

private val DUE_TO_END = raged(103, ActiveEffect.Lasts.UntilCastersTurnEnds)

private val BOTH_RAGES_SPENT = Actor.Spent(mapOf(Actor.Resource.of("rage") to 2))

private fun aBarbarianDueToEnd(budget: Actor.Budget = Actor.Budget.Whole) = aBarbarian(*DUE_TO_END.toTypedArray(), budget = budget)

private fun beside(barbarian: Actor) = aGoblinBesideTheBarbarian(barbarian).inRound(3)

private fun DndState.offersExtending(): Boolean = EXTEND_OPTION in offeredTurn()

class RageExtendedTest {
    @Test
    fun `a barbarian whose rage would end this turn may extend it in a wolf's form keeping its features, and not keeping none`() {
        // Given
        val expected = listOf(listOf(EXTENDING), emptyList())

        // When
        val actual = listOf(setOf(Kept.Features), emptySet()).map { aBarbarianDueToEnd().inAWolfsForm(it).extensions() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian whose rage would end this turn may extend it`() {
        // Given
        val expected = true

        // When
        val actual = beside(aBarbarianDueToEnd()).offersExtending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that raged this turn is not offered to extend it`() {
        // Given
        val expected = false

        // When
        val actual = beside(aBarbarian(*raged(103).toTypedArray())).offersExtending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with its bonus action spent may not extend its rage`() {
        // Given
        val expected = false

        // When
        val actual = beside(aBarbarianDueToEnd(BONUS_ACTION_SPENT)).offersExtending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm barbarian is not offered to extend a rage`() {
        // Given
        val expected = false

        // When
        val actual = beside(aBarbarian()).offersExtending()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extending spends the bonus action and extends the rage`() {
        // Given
        val expected = listOf(
            DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction),
            DndEvent.EffectExtended(PLAYER, RAGE_SOURCE),
        ).map { Occurrence.Own(it) }

        // When
        val actual = beside(aBarbarianDueToEnd()).running(DndFrame.TakeAction(PLAYER, EXTENDING)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a held barbarian with its action and rages spent waits on extending its rage before its turn ends`() {
        // Given
        val held = aBarbarian(*(DUE_TO_END + grappledBy(GOBLIN)).toTypedArray(), budget = ACTION_SPENT, spent = BOTH_RAGES_SPENT)
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = beside(held).running(DndFrame.AfterAction(PLAYER)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `extending is worth nothing to a barbarian that can still attack`() {
        // Given
        val expected = 0.0

        // When
        val actual = beside(aBarbarianDueToEnd()).worthOfTheTurns(EXTENDING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sensible barbarian beside a goblin swings rather than extending its rage`() {
        // Given
        val expected = swinging("longsword", GOBLIN)

        // When
        val actual = beside(aBarbarianDueToEnd()).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sensible barbarian with its action spent extends its rage`() {
        // Given
        val expected = EXTEND_OPTION.id

        // When
        val actual = beside(aBarbarianDueToEnd(ACTION_SPENT)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorely hurt barbarian with its action spent drinks its potion rather than extending its rage`() {
        // Given
        val hurt = aBarbarianDueToEnd(ACTION_SPENT).let { it.copy(hp = 2, inventory = Actor.Inventory(it.inventory.items + srdItem("potion-of-healing"), emptyList())) }
        val expected = Option.Id("item:srd52:item/potion-of-healing|player")

        // When
        val actual = beside(hurt).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
