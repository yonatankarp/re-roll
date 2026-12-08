package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest gives back of Channel Divinity: a Short Rest one use, a Long Rest every use. What is left spent is carried
// by the rest's own event. The level 2 cleric pregen, with its two uses.

/** What the level 2 cleric pregen still has spent once [rest] ends, having spent [spent] before it. */
private fun spentAfter(rest: Rest, spent: Actor.Spent): Actor.Spent {
    val resting = aRunAs(SRD_CLERIC).withPlayer { it.copy(spent = spent, build = clericPregen(2).built()) }
    return resting.running(DndFrame.FinishRest(rest)).events.filterIsInstance<Occurrence.Own<DndEvent>>()
        .map { it.event }.filterIsInstance<DndEvent.Rested>().single().spent
}

class ChannelDivinityRestTest {
    @Test
    fun `a short rest gives back one of two uses spent`() {
        // Given
        val expected = usesSpent("cleric-channel-divinity" to 1)

        // When
        val actual = spentAfter(Rest.Short, usesSpent("cleric-channel-divinity" to 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives back the one use spent`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Short, usesSpent("cleric-channel-divinity" to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back both`() {
        // Given
        val expected = Actor.Spent.Nothing

        // When
        val actual = spentAfter(Rest.Long, usesSpent("cleric-channel-divinity" to 2))

        // Then
        assertEquals(expected, actual)
    }
}
