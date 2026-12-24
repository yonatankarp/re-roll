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
    fun `the tools picked are named by their words and hold the run to nothing`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = toldOfAPregen(aPregen("{ kind: tools, values: [Smith's Tools] }"))

        // Then
        assertEquals(expected, actual)
    }
}
