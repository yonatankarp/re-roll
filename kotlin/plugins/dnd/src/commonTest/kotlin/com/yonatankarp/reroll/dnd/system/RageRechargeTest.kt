package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest gives back of the barbarian's two rages: a Short Rest one, a Long Rest both.

/** What the player playing the barbarian still has spent once [rest] ends, having spent [spent] before it. */
private fun spentAfter(rest: Rest, spent: Actor.Spent): Actor.Spent {
    val resting = aRunAs(SRD_FIGHTER).withPlayer { it.copy(spent = spent, build = SRD_BARBARIAN.build) }
    return resting.running(DndFrame.FinishRest(rest)).events.filterIsInstance<Occurrence.Own<DndEvent>>()
        .map { it.event }.filterIsInstance<DndEvent.Rested>().single().spent
}

class RageRechargeTest {
    @Test
    fun `a short rest gives back one of two rages spent`() {
        // Given
        val expected = usesSpent("rage" to 1)

        // When
        val actual = spentAfter(Rest.Short, usesSpent("rage" to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives back the one rage spent`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Short, usesSpent("rage" to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back both rages`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Long, usesSpent("rage" to 2))

        // Then
        assertEquals(expected, actual)
    }
}
