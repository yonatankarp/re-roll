package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SaveFlawTest {
    private val d6 = PluginId.of("d6")

    @Test
    fun `each flaw of a save is told in its own words`() {
        // Given
        val expected = listOf(
            "The save file isn't a save",
            "Unknown save format 2: this save was made by a newer version of Re-roll",
            "Unknown save format 0",
            "This save uses the \"tarot\" system, not \"d6\"",
            "Invalid save file: nothing readable at save.log.1.input.option",
            "Invalid save file: unknown kind \"madeUp\" at save.log.1.events.0",
        )

        // When
        val actual = listOf(
            SaveFlaw.Garbled,
            SaveFlaw.NewerFormat("2"),
            SaveFlaw.UnknownFormat("0"),
            SaveFlaw.AnotherSystem("tarot", d6),
            SaveFlaw.Malformed("save.log.1.input.option"),
            SaveFlaw.UnknownKind("save.log.1.events.0", "madeUp"),
        ).map { it.said }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of the system it is read for cannot be found to be of another`() {
        // Given
        val expected = "A save of the system it is read for is of no other"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { SaveFlaw.AnotherSystem("d6", d6) }.message

        // Then
        assertEquals(expected, actual)
    }
}
