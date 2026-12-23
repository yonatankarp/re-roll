package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A rest needs at least 1 Hit Point to start (SRD 5.2.1, Rules Glossary, Short Rest and Long Rest): a member at 0 Hit
// Points, dying or Stable, begins none, so gains nothing from it.

private val PLAYER = ActorId.PLAYER

class RestAtZeroHitPointsTest {
    @Test
    fun `a member at 0 hit points begins no rest, one at 1 does`() {
        // Given
        val party = aRunAs(SRD_FIGHTER).withPlayerAt(hp = 1).joinedBy(fighter(ALLY, hp = 0, successes = 3))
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
}
