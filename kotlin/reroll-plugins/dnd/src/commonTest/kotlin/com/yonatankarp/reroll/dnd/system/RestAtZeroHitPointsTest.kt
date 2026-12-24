package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A rest needs at least 1 Hit Point to start (SRD 5.2.1, Rules Glossary, Short Rest and Long Rest): a member at 0 Hit
// Points, dying or Stable, begins none, so gains nothing from it.

private val PLAYER = ActorId.PLAYER

class RestAtZeroHitPointsTest {
    @Test
    fun `a member at 0 hit points begins no rest, one at 1 does, and no foe begins one`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 1).joinedBy(fighter(ALLY, hp = 0, successes = 3), goblin(hp = 3))
        val expected = RestStart(mapOf(PLAYER to RestStart.Member(1, 0)))

        // When
        val actual = party.restStart()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rest's start refuses a member at 0 hit points`() {
        // When
        val actual = assertFailsWith<IllegalArgumentException> { RestStart.Member(0, 0) }.message

        // Then
        assertEquals("A creature begins a rest with 1 or more Hit Points, not 0", actual)
    }

    @Test
    fun `a player at 0 hit points fights none of its diseases after a long rest it could not begin`() {
        // Given
        val sick = aSickFighter(1, infected(GIGGLES), hp = 0)
        val expected = listOf(Occurrence.Own(DndEvent.RestFinished(Rest.Long, 8)))

        // When
        val actual = sick.running(DndFrame.FinishRest(Rest.Long, sick.restStart()), noDice(), RULES_WITH_DISEASES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player the rest's start names, at 0 hit points now, fights none of its diseases after the long rest`() {
        // Given
        val sick = aSickFighter(1, infected(GIGGLES), hp = 0)
        val start = RestStart(mapOf(PLAYER to RestStart.Member(5, 0)))
        val expected = listOf(Occurrence.Own(DndEvent.RestFinished(Rest.Long, 8)))

        // When
        val actual = sick.running(DndFrame.FinishRest(Rest.Long, start), noDice(), RULES_WITH_DISEASES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a player at 0 hit points still comes a long rest nearer to a disease's symptoms, as the days pass`() {
        // Given
        val sick = aSickFighter(0, infected(BONE_ACHE, onset = 2), hp = 0)
        val expected = listOf(
            Occurrence.Own(DndEvent.DiseaseChanged(PLAYER, infected(BONE_ACHE, onset = 1))),
            Occurrence.Own(DndEvent.RestFinished(Rest.Long, 8)),
        )

        // When
        val actual = sick.running(DndFrame.FinishRest(Rest.Long, sick.restStart()), noDice(), RULES_WITH_DISEASES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest's choice is only ever the player's who began the rest`() {
        // Given
        val start = RestStart(mapOf(ALLY to RestStart.Member(5, 0)))

        // When
        val actual = assertFailsWith<IllegalArgumentException> { ShortRestChoice(null, gear = false, start) }.message

        // Then
        assertEquals("Only a player who began the Short Rest chooses in it", actual)
    }

    @Test
    fun `a hit die spent by a player at 0 hit points, left out of the rest's start, heals nothing and the rest goes on`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = Actor.DeathSaves(3, 0)) }
        val start = party.restStart()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(Next.Run(DndFrame.ShortRestStep(start)))

        // When
        val actual = party.running(DndFrame.SpendHitDie(start)).let { it.events to it.next }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally the rest's start names, at 0 hit points now, gains nothing from a long rest`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(fighter(ALLY, hp = 0, successes = 3))
        val start = RestStart(party.restStart().members + (ALLY to RestStart.Member(5, 0)))

        // When
        val actual = party.running(DndFrame.FinishRest(Rest.Long, start)).events.gainsOf(ALLY)

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a dead member the rest's start names gains nothing from a long rest`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).joinedBy(fighter(ALLY, hp = 5, exhaustion = 6))
        val start = RestStart(party.restStart().members + (ALLY to RestStart.Member(5, 0)))

        // When
        val actual = party.running(DndFrame.FinishRest(Rest.Long, start)).events.gainsOf(ALLY)

        // Then
        assertEquals(emptyList(), actual)
    }
}

private fun List<Occurrence<DndEvent>>.gainsOf(id: ActorId): List<DndEvent> =
    filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filter { (it as? DndEvent.ToActor)?.actor == id }
