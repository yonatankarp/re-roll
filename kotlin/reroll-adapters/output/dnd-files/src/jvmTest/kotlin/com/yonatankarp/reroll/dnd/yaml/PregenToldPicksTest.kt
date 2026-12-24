package com.yonatankarp.reroll.dnd.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A pick the rules do not play yet still names content by id, and each id it names is held to the run.
class PregenToldPicksTest {
    @Test
    fun `a feature picked that no plugin of the run holds is told`() {
        // Given
        val expected = listOf("unknown reference \"srd52:feature/no-such-feature\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: features, values: ['srd52:feature/skilled', 'srd52:feature/no-such-feature'] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass picked is held to the run`() {
        // Given
        val expected = listOf("unknown reference \"srd52:subclass/no-such-subclass\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: subclass, values: ['srd52:subclass/no-such-subclass'] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon picked is held to the run`() {
        // Given
        val expected = listOf("unknown reference \"srd52:item/no-such-weapon\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: weapons, values: ['srd52:item/no-such-weapon'] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell picked for a feat is held to the run though the feat's spells are not played yet`() {
        // Given
        val expected = listOf("unknown reference \"srd52:spell/no-such-spell\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: spells, values: ['srd52:spell/no-such-spell'], feat: 'srd52:feat/magic-initiate' }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon mastered for a feat is held to the run though the feat's masteries are not played yet`() {
        // Given
        val expected = listOf("unknown reference \"srd52:item/no-such-weapon\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: weaponMastery, values: ['srd52:item/no-such-weapon'], feat: 'srd52:feat/weapon-master' }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool picked that no plugin of the run holds is told`() {
        // Given
        val expected = listOf("unknown reference \"srd52:item/no-such-tool\"")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: tools, values: ['srd52:item/no-such-tool'] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool picked by its words is refused`() {
        // Given
        val expected = listOf("0.build.levels.0.answers: must look like plugin:kind/name")

        // When
        val actual = toldOfAPregen(aPregen("{ kind: tools, values: [Smith's Tools] }"))

        // Then
        assertEquals(expected, actual)
    }
}
