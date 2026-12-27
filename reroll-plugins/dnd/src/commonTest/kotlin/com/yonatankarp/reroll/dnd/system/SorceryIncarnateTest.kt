package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.SORCERY_INCARNATE
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Sorcery Incarnate's Innate Sorcery for 2 Sorcery Points: offered only with no use of Innate Sorcery left and 2 points
// to spend, it leaves Innate Sorcery's own changes, so it never raises the save DC of the sorcerer's spells by 2. A level
// 7 sorcerer (proficiency +3, Charisma 10: spell save DC 11) 20 feet from a goblin, in the third round.

private val PLAYER = ActorId.PLAYER

private val INNATE_USES = Actor.Resource.of("innate-sorcery")

private val SORCERY_POINTS = Actor.Resource.of("sorcery-points")

private val INCARNATE_OPTION = Option(Option.Id("feature:srd52:feature/sorcery-incarnate:0|player"), "Sorcery Incarnate")

private val INCARNATING = TurnChoice.UseFeature(PLAYER, SORCERY_INCARNATE.id, 0, "Sorcery Incarnate")

/** The level 7 sorcerer having spent [spent], with [effects] on it. */
private fun anIncarnateSorcerer(vararg spent: Pair<Actor.Resource, Int>, effects: List<ActiveEffect> = emptyList()) =
    aSorcerer(*effects.toTypedArray(), spent = Actor.Spent(spent.toMap()), pregen = SRD_SORCERER_INCARNATE)

class SorceryIncarnateTest {
    @Test
    fun `a sorcerer with a use of innate sorcery left is not offered it for sorcery points`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(anIncarnateSorcerer(INNATE_USES to 1))
        val expected = false

        // When
        val actual = INCARNATE_OPTION in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer with no use of innate sorcery left is offered it for sorcery points`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(anIncarnateSorcerer(INNATE_USES to 2))
        val expected = true

        // When
        val actual = INCARNATE_OPTION in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer with one sorcery point left is not offered it`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(anIncarnateSorcerer(INNATE_USES to 2, SORCERY_POINTS to 6))
        val expected = false

        // When
        val actual = INCARNATE_OPTION in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it spends the bonus action and two sorcery points and leaves innate sorcery's changes for ten rounds`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(anIncarnateSorcerer(INNATE_USES to 2)).inRound(3)
        val paid = listOf(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction), DndEvent.ResourceSpent(PLAYER, SORCERY_POINTS, 2))
        val expected = (paid + unleashed(13).map { DndEvent.EffectAdded(PLAYER, it) }).map { Occurrence.Own(it) }

        // When
        val actual = fight.running(DndFrame.TakeAction(PLAYER, INCARNATING)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taken while innate sorcery is still on it raises the save dc of the sorcerer's spells by one alone`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(anIncarnateSorcerer(INNATE_USES to 2, effects = unleashed(11))).inRound(3)
        val rulebook = rulebookOf(SRD_SORCERER_INCARNATE)
        val expected = 12

        // When
        val actual = fight.after(fight.running(DndFrame.TakeAction(PLAYER, INCARNATING)).events)
            .actors.getValue(PLAYER).spellSaveDc(FIRE_BOLT.id, rulebook)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer granted sorcery incarnate without innate sorcery is not offered it`() {
        // Given
        val fight = aGoblinOffFromTheSorcerer(aSorcerer(pregen = SRD_SORCERER_INCARNATE_ONLY))
        val expected = false

        // When
        val actual = INCARNATE_OPTION in fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
