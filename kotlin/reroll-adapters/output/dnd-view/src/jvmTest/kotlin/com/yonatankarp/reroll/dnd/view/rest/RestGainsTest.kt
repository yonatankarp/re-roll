package com.yonatankarp.reroll.dnd.view.rest

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a rest gave a member, in words: Hollis Brand, the fighter pregen, after a Short Rest and after a Long Rest.

private fun hitDiceSpent(count: Int) = Actor.Spent(mapOf(Actor.Resource.HitDice to count))

class RestGainsTest {
    @Test
    fun `a short rest tells the hit points healed and the hit dice spent`() {
        // Given
        val rested = listOf(
            DndEvent.Rested(ActorId.PLAYER, Rest.Short, 12, hitDiceSpent(1), 6, 1),
            DndEvent.Rested(ActorId.PLAYER, Rest.Short, 26, hitDiceSpent(3), 11, 2),
            DndEvent.Rested(ActorId.PLAYER, Rest.Short, 12, Actor.Spent.Nothing, 0, 0),
        )
        val expected = listOf("+6 HP, 1 Hit Die spent", "+11 HP, 2 Hit Dice spent", "+0 HP, 0 Hit Dice spent")

        // When
        val actual = rested.map { gained(it, HOLLIS_CHOSEN) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest tells the hit points healed and the hit dice it gave back`() {
        // Given
        val spent = HOLLIS_CHOSEN.apply(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.HitDice, 1))
        val rested = DndEvent.Rested(ActorId.PLAYER, Rest.Long, 12, Actor.Spent.Nothing, 7, 0)
        val expected = listOf("+7 HP, 1 Hit Die regained", "+7 HP, 0 Hit Dice regained")

        // When
        val actual = listOf(gained(rested, spent), gained(rested, HOLLIS_CHOSEN))

        // Then
        assertEquals(expected, actual)
    }
}
