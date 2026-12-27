package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest gives back of Favored Enemy's uses: a Short Rest none, so the rest's own event carries the use still
// spent, and a Long Rest both.

/** What the ranger with Favored Enemy still has spent once [rest] ends, having spent [spent] before it. */
private fun spentAfter(rest: Rest, spent: Actor.Spent): Actor.Spent {
    val resting = aRunAs(SRD_FAVORED_RANGER, FAVORED_RANGER_RULES).withPlayer { it.copy(spent = spent) }
    return resting.running(DndFrame.FinishRest(rest, resting.restStart()), rules = FAVORED_RANGER_RULES).events.filterIsInstance<Occurrence.Own<DndEvent>>()
        .map { it.event }.filterIsInstance<DndEvent.Rested>().single().spent
}

class FavoredEnemyRestTest {
    @Test
    fun `a short rest gives back no use spent`() {
        // Given
        val expected = usesSpent("favored-enemy" to 1)

        // When
        val actual = spentAfter(Rest.Short, usesSpent("favored-enemy" to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back both`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Long, usesSpent("favored-enemy" to 2))

        // Then
        assertEquals(expected, actual)
    }
}
