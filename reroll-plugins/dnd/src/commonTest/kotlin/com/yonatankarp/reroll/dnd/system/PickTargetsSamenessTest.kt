package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Choosing a spell's targets asked again of the same state is the same decision, so a replay of the same run compares
// equal; so are the steps of choosing and casting at the same creatures. The wizard on 5,5 facing goblin warriors on
// 5,4 and 6,4.

private val PLAYER = ActorId.PLAYER

private fun theWizardFacingTwoGoblins() =
    anArena(aWizard(1) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 4) to Square(6, 4))

private fun aPick(picked: List<ActorId>) = PickTargets(
    PLAYER, Picking.OfSpell(MAGIC_MISSILE_ID, null), listOf(PickTargets.Candidate(GOBLIN, 10), PickTargets.Candidate(GOBLIN_2, 4)), 3,
    true, picked,
)

class PickTargetsSamenessTest {
    @Test
    fun `the choice of target asked twice is the same decision`() {
        // Given
        val expected = theWizardFacingTwoGoblins().askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN)))
        val expectedHash = expected.hashCode()

        // When
        val actual = theWizardFacingTwoGoblins().askedBy(choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN)))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `the choice of target with others picked is not the same`() {
        // Given
        val expected = aPick(listOf(GOBLIN))

        // When
        val actual = aPick(listOf(GOBLIN_2))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `choosing the same targets again is the same step`() {
        // Given
        val expected = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN, GOBLIN_2))
        val expectedHash = expected.hashCode()

        // When
        val actual = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN, GOBLIN_2))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `choosing with another slot is not the same step`() {
        // Given
        val expected = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN))

        // When
        val actual = choosingTargets(MAGIC_MISSILE_ID, listOf(GOBLIN), slot = 2)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `casting at the same creatures in the same order is the same step`() {
        // Given
        val expected = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, Spell.Level.of(1), listOf(GOBLIN, GOBLIN_2))
        val expectedHash = expected.hashCode()

        // When
        val actual = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, Spell.Level.of(1), listOf(GOBLIN, GOBLIN_2))
        val actualHash = actual.hashCode()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedHash, actualHash)
    }

    @Test
    fun `casting at them in another order is not the same step`() {
        // Given
        val expected = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN, GOBLIN_2))

        // When
        val actual = DndFrame.CastAt(PLAYER, MAGIC_MISSILE_ID, null, listOf(GOBLIN_2, GOBLIN))

        // Then
        assertNotEquals(expected, actual)
    }
}
