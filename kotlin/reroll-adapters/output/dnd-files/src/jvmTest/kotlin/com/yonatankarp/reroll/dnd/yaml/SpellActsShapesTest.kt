package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a spell does something, by the shape of what its activation resolves to, cast by the rules or not.
class SpellActsShapesTest {
    private fun acts(resolution: String): Boolean =
        aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, $resolution").acts

    @Test
    fun `a spell attack knocking prone on a hit acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("resolution: { kind: attack, attack: { type: spell }, damage: [], onHit: [{ kind: applyCondition, condition: prone }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack healing on a miss acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("resolution: { kind: attack, attack: { type: spell }, damage: [], onMiss: [{ kind: heal, amount: { dice: 1d4 } }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell changing a creature's numbers on a made save acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onSuccess: [{ kind: modifier }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell deafening a creature that fails its save only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [{ kind: applyCondition, condition: deafened }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell grappling a creature that fails its save only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("resolution: { kind: save, ability: str, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [{ kind: applyCondition, condition: grappled }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell clearing exhaustion acts`() {
        // Given
        val expected = true

        // When
        val actual = acts("resolution: { kind: automatic, effects: [{ kind: exhaustion, clear: true }] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell giving exhaustion only tells`() {
        // Given
        val expected = false

        // When
        val actual = acts("resolution: { kind: automatic, effects: [{ kind: exhaustion }] }")

        // Then
        assertEquals(expected, actual)
    }
}
