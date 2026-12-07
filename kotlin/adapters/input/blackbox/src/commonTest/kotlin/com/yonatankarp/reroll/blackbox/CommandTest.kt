package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A command holds what the case wrote, whatever the reader of the case does with its lists afterwards.
class CommandTest {
    @Test
    fun `an act keeps its ids when the list it was read from changes`() {
        // Given
        val read = mutableListOf("0", "on")
        val expected = listOf("0", "on")

        // When
        val act = Command.Act(read)
        read.clear()
        val actual = act.ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a start keeps its settings when the map they were read from changes`() {
        // Given
        val read = mutableMapOf("pace" to "slow")
        val expected = mapOf("pace" to "slow")

        // When
        val start = Command.Start(PluginId.of("gate"), "gate-1", read)
        read["pace"] = "quick"
        val actual = start.settings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an act of no id is refused`() {
        // Given
        val expected = "An act answers at least one option"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Command.Act(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
