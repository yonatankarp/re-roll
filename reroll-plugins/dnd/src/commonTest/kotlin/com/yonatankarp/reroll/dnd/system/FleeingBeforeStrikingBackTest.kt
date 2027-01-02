package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard on 5,5 whispers 9 Psychic at a rival wizard on 5,3 who knows Hellish Rebuke. A failed Wisdom save makes the
// rival flee at once with its Reaction, so none is left to rebuke the wizard with; one that saves, or that cannot move,
// keeps its Reaction and may (srd52 dissonant-whispers, hellish-rebuke). The rival's Wisdom save shows the first face.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")
private val NINE_PSYCHIC = mapOf(DamageType.Psychic to 9)
private val HOLD = ActiveEffect.Source.of("test:spell/hold")

/** A wizard of the other side knowing Hellish Rebuke as its only levelled spell, with 20 Hit Points. */
private fun aRebukingRival(effects: List<ActiveEffect> = emptyList()): Actor {
    val wizard = aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20)
    return Actor(
        RIVAL, Actor.Side.Enemy, 20, 0, wizard.deathSaves, effects, wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    )
}

private fun theWhisperingWizardAt(rival: Actor): DndState =
    anArena(aWizardOnlyKnowing(DISSONANT_WHISPERS, 1, 20) to Square(5, 5), rival to Square(5, 3))

private val THE_RIVALS_SAVE = DndFrame.SavesAgainst(PLAYER, DISSONANT_WHISPERS.id, NINE_PSYCHIC, listOf(RIVAL), emptyList())

/** What the rival spent its Reaction on, each time it did: a spell, or null for the flight. */
private fun DndState.reactionsOfTheRival(vararg faces: Int): List<Spell.Id?> = played(THE_RIVALS_SAVE, *faces).events
    .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.BudgetSpent }
    .filter { it.actor == RIVAL && it.part == Actor.Budget.Part.Reaction }
    .map { it.spell }

class FleeingBeforeStrikingBackTest {
    @Test
    fun `a rival that fails flees with its reaction and casts no rebuke`() {
        // Given
        val fight = theWhisperingWizardAt(aRebukingRival())
        val expected = listOf<Spell.Id?>(null)

        // When
        val actual = fight.reactionsOfTheRival(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rival that saves does not flee and rebukes the wizard`() {
        // Given: the rebuke's 2d10 show 3 and 3, the wizard's Dexterity save 20
        val fight = theWhisperingWizardAt(aRebukingRival())
        val expected = listOf<Spell.Id?>(HELLISH_REBUKE.id)

        // When
        val actual = fight.reactionsOfTheRival(20, 3, 3, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rival held in place that fails has nowhere to flee, keeps its reaction and rebukes the wizard`() {
        // Given: Grappled, its Speed is 0
        val fight = theWhisperingWizardAt(aRebukingRival(effects = listOf(given(Condition.Grappled, PLAYER))))
        val expected = listOf<Spell.Id?>(HELLISH_REBUKE.id)

        // When
        val actual = fight.reactionsOfTheRival(1, 3, 3, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating rival saves to keep concentration, then flees, then is offered to strike back`() {
        // Given
        val fight = theWhisperingWizardAt(aRebukingRival().copy(concentratingOn = HOLD))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.ConcentrationSave(RIVAL, Dc.of(10))), Next.Run(DndFrame.FleeFrom(RIVAL, PLAYER)),
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 9))),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, DISSONANT_WHISPERS.id, NINE_PSYCHIC, listOf(RIVAL), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }
}
