package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A companion casts between fights by the player's rules: conscious, with a slot left, a spell that helps someone of
// the party. Where it helps more than one, the player is asked on whom, or never mind. The player, the fighter pregen,
// hurt to 3; the cleric pregen at level 1 as the companion.

private val PLAYER = ActorId.PLAYER
private val CURE = DndEffect.CastBetween(ALLY, CURE_WOUNDS.id, ritual = false)

/** The fighter hurt to 3 Hit Points, between fights, with [cleric] in the party. */
private fun theHurtFighterWith(cleric: Actor = aLevel1ClericCompanion()) = aRunAs(SRD_FIGHTER).withPlayerAt(3).joinedBy(cleric)

class CompanionsCastBetweenFightsTest {
    @Test
    fun `a cleric companion is offered its healing spells for the hurt player`() {
        // Given
        val expected = listOf("cast:ally:srd52:spell/cure-wounds" to false, "cast:ally:srd52:spell/healing-word" to false)

        // When
        val actual = theHurtFighterWith().castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion down at 0 hit points casts nothing`() {
        // Given
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = theHurtFighterWith(aLevel1ClericCompanion(hp = 0)).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion with both slots spent casts nothing`() {
        // Given
        val expected = emptyList<Pair<String, Boolean>>()

        // When
        val actual = theHurtFighterWith(aLevel1ClericCompanion(spent = slotsSpent(1 to 2))).castsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companions slot spent between fights stays spent`() {
        // Given
        val run = theHurtFighterWith()
        val expected = 1

        // When
        val cast = run.after(run.applying(CURE, seeded("cure")).events)
        val actual = cast.afterAll(DndEvent.TimePassed(1)).actors.getValue(ALLY).spent[Actor.Resource.SpellSlot(1)]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both the player and the companion hurt the player is asked on whom, or never mind`() {
        // Given
        val run = theHurtFighterWith(aLevel1ClericCompanion(hp = 2))
        val expected = listOf("player", "ally", "never-mind")

        // When
        val actual = run.applying(CURE).decisionAsked().options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answered with the companion it is cast on the companion`() {
        // Given
        val run = theHurtFighterWith(aLevel1ClericCompanion(hp = 2))
        val expected = DndFrame.CastBetween(ALLY, CURE_WOUNDS.id, ritual = false, ALLY)

        // When
        val actual = run.applying(CURE).decisionAsked().answered(Option.Id("ally"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answered never mind nothing is cast`() {
        // Given
        val run = theHurtFighterWith(aLevel1ClericCompanion(hp = 2))
        val expected = DndFrame.ChooseSomethingElse

        // When
        val actual = run.applying(CURE).decisionAsked().answered(CastOn.NEVER_MIND.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast on the companion it spends the companions slot and heals the companion`() {
        // Given
        val run = theHurtFighterWith(aLevel1ClericCompanion(hp = 2))
        val expected = listOf(DndEvent.ResourceSpent(ALLY, Actor.Resource.SpellSlot(1), 1)) to ALLY

        // When
        val events = run.running(DndFrame.CastBetween(ALLY, CURE_WOUNDS.id, ritual = false, ALLY), seeded("cure")).ownEvents()
        val actual = events.take(1) to events.filterIsInstance<DndEvent.Healed>().single().actor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answered with a member it no longer helps the cast is refused`() {
        // Given
        val run = theHurtFighterWith(aLevel1ClericCompanion())
        val expected = "ally can't cast srd52:spell/cure-wounds on ally now"

        // When
        val actual = assertFailsWith<Refusal> {
            run.running(DndFrame.CastBetween(ALLY, CURE_WOUNDS.id, ritual = false, ALLY), seeded("cure"))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
