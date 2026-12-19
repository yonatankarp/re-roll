package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The fighter pregen at level 1 earns points from the story: one advance of the party for each level the points
// reach past its own, however far past.
class XpAwardTest {
    @Test
    fun `an award is told and the party goes up once for each level its points reach`() {
        // Given
        val table = listOf(
            // points before, points awarded, times the party goes up
            Triple(0, 299, 0),
            Triple(0, 300, 1),
            Triple(299, 1, 1),
            Triple(100, 200, 1),
            Triple(0, 900, 2),
            Triple(0, 2_700, 3),
        )
        val expected = table.map { (_, amount, times) ->
            listOf(Occurrence.Own(DndEvent.XpAwarded(amount))) to List(times) { Next.Run(DndFrame.AdvanceParty) }
        }

        // When
        val actual = table.map { (xp, amount, _) ->
            val result = THE_RULES.applyEffect(DndEffect.AwardXp(amount), aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = xp), noDice())
            result.events to result.next
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level the points passed before but the character never took is counted again`() {
        // Given
        val behind = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = 300)
        val expected = List(2) { Next.Run(DndFrame.AdvanceParty) }

        // When
        val actual = THE_RULES.applyEffect(DndEffect.AwardXp(600), behind, noDice()).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the points awarded are added to the player's`() {
        // Given
        val party = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = 100)
        val expected = aPartyOf(thePlayerAsPregen(SRD_FIGHTER), xp = 350).xp

        // When
        val actual = party.apply(DndEvent.XpAwarded(250)).xp

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an award of no points is not one`() {
        // Given
        val expected = "An award is 1 Experience Point or more, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEffect.AwardXp(0) }.message

        // Then
        assertEquals(expected, actual)
    }
}
