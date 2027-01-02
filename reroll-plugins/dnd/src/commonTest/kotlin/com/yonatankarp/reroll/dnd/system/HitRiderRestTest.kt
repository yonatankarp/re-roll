package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A goliath's Giant Ancestry uses (HitRiderFixture) come back on a Long Rest, all of them, and not on a Short Rest.

/** The goliath out of a fight, one giant-ancestry use spent on Fire's Burn. */
private fun aGoliathHavingBurned(): DndState = DndState(listOf(aGoliath(FIRE, spent = 1)), ARENA_PURSE)

/** The giant-ancestry uses the goliath has spent once [rest] is over. */
private fun DndState.spentAfter(rest: Rest): Int =
    after(restFinished(rest, restStart(), this, RIDER_RULEBOOK)).actors.getValue(ActorId.PLAYER).spent[Actor.Resource.of(GIANT_ANCESTRY.name)]

class HitRiderRestTest {
    @Test
    fun `a long rest gives the goliath back the use it spent`() {
        // Given
        val expected = 0

        // When
        val actual = aGoliathHavingBurned().spentAfter(Rest.Long)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest leaves the use spent`() {
        // Given
        val expected = 1

        // When
        val actual = aGoliathHavingBurned().spentAfter(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }
}
