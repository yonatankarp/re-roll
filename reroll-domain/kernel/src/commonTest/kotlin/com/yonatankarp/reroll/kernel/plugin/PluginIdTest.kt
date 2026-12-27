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

    // An id names a folder, and Windows drops a trailing dot from a folder's name, so two ids would share one.
    @Test
    fun `an id ending in a dot is refused`() {
        // Given
        val expected = listOf<PluginId?>(null, null)

        // When
        val actual = listOf(PluginId.parse("phb."), PluginId.parse("phb.2024."))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name windows keeps for a device is refused with or without an extension`() {
        // Given
        val names = listOf("con", "prn", "aux", "nul", "com0", "com9", "lpt1", "lpt9", "con.2024", "nul.x")
        val expected = names.associateWith { null }

        // When
        val actual = names.associateWith { PluginId.parse(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id that a device name only begins or ends is kept`() {
        // Given
        val names = listOf("console", "com10", "auxiliary", "null", "lpt", "con-man", "x.con")
        val expected = names

        // When
        val actual = names.map { PluginId.parse(it)?.value }

        // Then
        assertEquals(expected, actual)
    }
}
