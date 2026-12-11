package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Whether a spell does something, by the shape of what its activation resolves to, cast by the rules or not.
class SpellActsShapesTest {
    private fun acts(resolution: String): Boolean =
        aSpellCast("cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, $resolution").acts

    @Test
    fun `a spell acts only where what it does on a hit, a miss or a save plays`() {
        // Given
        val rows = mapOf(
            "a spell attack knocking prone on a hit acts" to ("resolution: { kind: attack, attack: { type: spell }, damage: [], onHit: [{ kind: applyCondition, condition: prone }] }" to true),
            "a spell attack healing on a miss acts" to ("resolution: { kind: attack, attack: { type: spell }, damage: [], onMiss: [{ kind: heal, amount: { dice: 1d4 } }] }" to true),
            "a spell changing a creature's numbers on a made save acts" to ("resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onSuccess: [{ kind: modifier }] }" to true),
            "a spell deafening a creature that fails its save only tells" to ("resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [{ kind: applyCondition, condition: deafened }] }" to false),
            "a spell grappling a creature that fails its save only tells" to ("resolution: { kind: save, ability: str, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [{ kind: applyCondition, condition: grappled }] }" to false),
            "a spell clearing exhaustion acts" to ("resolution: { kind: automatic, effects: [{ kind: exhaustion, clear: true }] }" to true),
            "a spell giving exhaustion only tells" to ("resolution: { kind: automatic, effects: [{ kind: exhaustion }] }" to false),
        )
        val expected = rows.mapValues { (_, row) -> row.second }

        // When
        val actual = rows.mapValues { (_, row) -> acts(row.first) }

        // Then
        assertEquals(expected, actual)
    }
}
