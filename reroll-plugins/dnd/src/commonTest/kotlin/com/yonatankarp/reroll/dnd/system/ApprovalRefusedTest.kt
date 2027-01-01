package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Only a living companion approves: an approval for anyone else in the run is no state a run can be in.
class ApprovalRefusedTest {
    @Test
    fun `the player approving their own choice is refused`() {
        // Given
        val expected = "Only a living companion approves, not player"

        // When
        val actual = assertFailsWith<Refusal> { aCampWith().apply(DndEvent.Approved(ActorId.PLAYER, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature summoned to the party approving is refused`() {
        // Given
        val camp = aCampWith(aSummonedGoblin())
        val expected = "Only a living companion approves, not summoned"

        // When
        val actual = assertFailsWith<Refusal> { camp.apply(DndEvent.Approved(ActorId("summoned"), 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster the party fights approving is refused`() {
        // Given
        val camp = aCampWith(goblin())
        val expected = "Only a living companion approves, not goblin"

        // When
        val actual = assertFailsWith<Refusal> { camp.apply(DndEvent.Approved(GOBLIN, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead companion approving is refused`() {
        // Given
        val camp = aCampWith(aDyingCompanion(ALLY_2, failures = 3))
        val expected = "Only a living companion approves, not ${ALLY_2.value}"

        // When
        val actual = assertFailsWith<Refusal> { camp.apply(DndEvent.Approved(ALLY_2, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion dying with no saves failed yet still approves`() {
        // Given
        val camp = aCampWith(aDyingCompanion(ALLY_2))
        val expected = mapOf(ALLY_2 to 1)

        // When
        val actual = camp.apply(DndEvent.Approved(ALLY_2, 1)).approval

        // Then
        assertEquals(expected, actual)
    }
}

/** The fighter pregen and a living companion at camp, with [others] beside them. */
private fun aCampWith(vararg others: Actor) = DndState(listOf(thePlayerAsPregen(SRD_FIGHTER), aCompanion(ALLY)) + others)
