package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// An effect of a kind only certain lists act on is told where it is placed in a list that never reads it.
class LintTest {
    private fun linted(entry: String): List<String> = itemsOf("- $entry\n").flatMap(::lintEntry)

    @Test
    fun `effects in the lists a resolution reads are read there`() {
        // Given
        val entry = "{ id: x:spell/a, resolution: { onHit: [{ kind: teleport }], effects: [{ kind: zone }] } }"
        val expected = emptyList<String>()

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect placed in a list that never reads its kind is told with its place`() {
        // Given
        val entry = "{ id: x:spell/a, effects: [{ kind: heal }, { kind: zone }], passives: [{ kind: aura, effects: [{ kind: summon }] }] }"
        val expected = listOf(
            "effect zone at effects.1 is never read there",
            "effect summon at passives.0.effects.0 is never read there",
        )

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shape's effects stand in for its resolution's`() {
        // Given
        val entry = "{ id: x:spell/a, shapes: [{ effects: [{ kind: zone }] }] }"
        val expected = emptyList<String>()

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rider's effects and its bearer's own teleport are read`() {
        // Given
        val entry = "{ id: x:spell/a, riders: [{ kind: activationRider, effects: [{ kind: counter }], self: [{ kind: teleport }] }] }"
        val expected = emptyList<String>()

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `allies take only their reactions from their effects`() {
        // Given
        val entry = "{ id: x:spell/a, allies: { effects: [{ kind: reactionAttack }, { kind: strike }] } }"
        val expected = listOf("effect strike at allies.effects.1 is never read there")

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction's own effects are read and the bearer's own list takes only a teleport`() {
        // Given
        val entry = "{ id: x:spell/a, reactions: [{ selfEffects: [{ kind: reroll }] }], alsoSelf: [{ kind: teleport }, { kind: zone }] }"
        val expected = listOf("effect zone at alsoSelf.1 is never read there")

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect that is no item of a list is not told`() {
        // Given
        val entry = "{ id: x:spell/a, effect: { kind: zone } }"
        val expected = emptyList<String>()

        // When
        val actual = linted(entry)

        // Then
        assertEquals(expected, actual)
    }
}
