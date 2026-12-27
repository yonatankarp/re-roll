package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// What each companion thinks of the player's choices, kept as the approval moves.
class ApprovalKeptTest {
    @Test
    fun `a companion's first approval is what it moved by`() {
        // Given
        val party = aPartyWithApproval()
        val expected = mapOf(ALLY to -2)

        // When
        val actual = party.apply(DndEvent.Approved(ALLY, -2)).approval

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval moved again is added to the companion's and leaves the others'`() {
        // Given
        val party = aPartyWithApproval(ALLY to 2, ALLY_2 to 5)
        val expected = mapOf(ALLY to -1, ALLY_2 to 5)

        // When
        val actual = party.apply(DndEvent.Approved(ALLY, -3)).approval

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval reaches the most a whole number holds either way`() {
        // Given
        val table = listOf(
            // approval before, moved by, approval after
            Triple(Int.MAX_VALUE - 1, 1, Int.MAX_VALUE),
            Triple(Int.MIN_VALUE + 1, -1, Int.MIN_VALUE),
        )
        val expected = table.map { (_, _, after) -> mapOf(ALLY to after) }

        // When
        val actual = table.map { (before, by, _) -> aPartyWithApproval(ALLY to before).apply(DndEvent.Approved(ALLY, by)).approval }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval past the most a whole number holds either way is refused`() {
        // Given
        val table = listOf(
            // approval before, moved by
            Int.MAX_VALUE to 1,
            Int.MIN_VALUE to -1,
        )
        val expected = table.map { "A companion's approval can't go past ${Int.MAX_VALUE} either way" }

        // When
        val actual = table.map { (before, by) ->
            assertFailsWith<Refusal> { aPartyWithApproval(ALLY to before).apply(DndEvent.Approved(ALLY, by)) }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the approval of someone not in the run is refused`() {
        // Given
        val expected = "Unknown actor stranger"

        // When
        val actual = assertFailsWith<Refusal> { aPartyWithApproval().apply(DndEvent.Approved(ActorId("stranger"), 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval the story asks to move by nothing is not one`() {
        // Given
        val expected = "Approval moves by more or less than 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEffect.Approval(0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion approving by nothing is not an approval`() {
        // Given
        val expected = "Approval moves by more or less than 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.Approved(ALLY, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an approval is kept as the run goes on`() {
        // Given
        val party = aPartyWithApproval(ALLY to 3)
        val expected = mapOf(ALLY to 3)

        // When
        val actual = party.apply(DndEvent.SurpriseSet(Actor.Side.Enemy)).approval

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two runs alike but for a companion's approval are not the same`() {
        // Given
        val expected = aPartyWithApproval(ALLY to 1)

        // When
        val actual = aPartyWithApproval(ALLY to 2)

        // Then
        assertNotEquals(expected, actual)
    }
}

/** The fighter pregen with two companions, each with the approval [kept] says. */
private fun aPartyWithApproval(vararg kept: Pair<ActorId, Int>) =
    DndState(listOf(thePlayerAsPregen(SRD_FIGHTER), aCompanion(ALLY), aCompanion(ALLY_2)), approval = kept.toMap())
