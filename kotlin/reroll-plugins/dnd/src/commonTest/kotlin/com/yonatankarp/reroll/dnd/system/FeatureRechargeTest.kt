package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest gives back of a Fighter's features: a Short Rest one use of Second Wind and every use of Action Surge,
// a Long Rest every use of both. What is left spent is carried by the rest's own event.

/** What the fighter pregen playing [build] still has spent once [rest] ends, having spent [spent] before it. */
private fun spentAfter(rest: Rest, spent: Actor.Spent, build: CharacterBuild? = null): Actor.Spent {
    val resting = aRunAs(SRD_FIGHTER).withPlayer { it.copy(spent = spent, build = build ?: it.build) }
    return resting.running(DndFrame.FinishRest(rest, resting.restStart())).events.filterIsInstance<Occurrence.Own<DndEvent>>()
        .map { it.event }.filterIsInstance<DndEvent.Rested>().single().spent
}

class FeatureRechargeTest {
    @Test
    fun `a short rest gives back the one use of second wind spent`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Short, usesSpent("second-wind" to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives back one of two uses of second wind spent`() {
        // Given
        val expected = usesSpent("second-wind" to 1)

        // When
        val actual = spentAfter(Rest.Short, usesSpent("second-wind" to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back every use of second wind`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Long, usesSpent("second-wind" to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives back action surge whole and one use of second wind`() {
        // Given
        val expected = usesSpent("second-wind" to 1)

        // When
        val actual = spentAfter(Rest.Short, usesSpent("second-wind" to 2, "action-surge" to 1), A_LEVEL_TWO_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back action surge and second wind whole`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Long, usesSpent("second-wind" to 2, "action-surge" to 1), A_LEVEL_TWO_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest keeps the hit dice spent while it gives back the features' uses`() {
        // Given
        val spent = Actor.Spent(
            mapOf(
                Actor.Resource.of("second-wind") to 1, Actor.Resource.of("action-surge") to 1,
                Actor.Resource.HitDice to 2,
            ),
        )
        val expected = Actor.Spent(mapOf(Actor.Resource.HitDice to 2))

        // When
        val actual = spentAfter(Rest.Short, spent, A_LEVEL_TWO_FIGHTER)

        // Then
        assertEquals(expected, actual)
    }
}
