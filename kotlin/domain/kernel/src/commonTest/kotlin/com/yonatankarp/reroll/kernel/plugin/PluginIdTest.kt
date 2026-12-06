package com.yonatankarp.reroll.kernel.plugin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PluginIdTest {
    // PluginId.of is for ids written in code: the same rule as parse, but a bad id is an error, not a null.
    @Test
    fun `a plugin id written in code must be valid`() {
        // Given
        val expected = PluginId.parse("phb.2024")
        val refused = listOf("", "Not Valid", "-srd52")
        val expectedRefusals = refused.associateWith { "Not a plugin id: $it" }

        // When
        val actual = PluginId.of("phb.2024")
        val actualRefusals = refused.associateWith { text ->
            assertFailsWith<IllegalArgumentException> { PluginId.of(text) }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }
}
