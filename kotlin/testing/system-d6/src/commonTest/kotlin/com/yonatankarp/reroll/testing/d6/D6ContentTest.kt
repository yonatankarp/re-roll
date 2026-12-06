package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun id(text: String) = requireNotNull(ContentId.parse(text))

class D6ContentTest {
    // EncounterSchema in tests/fixtures/system-d6/index.ts: foes is min(1).
    @Test
    fun `an encounter needs a foe`() {
        // Given
        val expected = "Encounter roadside needs a foe"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            D6Encounter(Encounter.Id("roadside"), emptyList())
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter keeps its foes when the callers list changes`() {
        // Given
        val foes = mutableListOf(id("a:foe/x"))
        val encounter = D6Encounter(Encounter.Id("roadside"), foes)
        val expected = listOf(id("a:foe/x"))

        // When
        foes.clear()
        val actual = encounter.foes

        // Then
        assertEquals(expected, actual)
    }

    // The fixture's schemas: gainLuck's amount and hasLuck's atLeast are both min(1).
    @Test
    fun `luck is counted from one`() {
        // Given
        val expectedGains = mapOf(
            0 to "Luck is gained one or more at a time, not 0",
            -1 to "Luck is gained one or more at a time, not -1",
        )
        val expectedAsks = mapOf(
            0 to "Having at least 0 luck is always true",
            -1 to "Having at least -1 luck is always true",
        )

        // When
        val actualGains = expectedGains.keys.associateWith { amount ->
            assertFailsWith<IllegalArgumentException> { GainLuck(amount) }.message
        }
        val actualAsks = expectedAsks.keys.associateWith { atLeast ->
            assertFailsWith<IllegalArgumentException> { HasLuck(atLeast) }.message
        }

        // Then
        assertEquals(expectedGains, actualGains)
        assertEquals(expectedAsks, actualAsks)
    }
}
