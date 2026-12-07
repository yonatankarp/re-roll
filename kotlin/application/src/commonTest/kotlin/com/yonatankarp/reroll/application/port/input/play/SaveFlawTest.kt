package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SaveFlawTest {
    private val d6 = PluginId.of("d6")
    private val tarot = PluginId.of("tarot")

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
            SaveFlaw.NewerFormat(2),
            SaveFlaw.UnknownFormat(0),
            SaveFlaw.AnotherSystem(tarot, d6),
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
        val actual = assertFailsWith<IllegalArgumentException> { SaveFlaw.AnotherSystem(d6, d6) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two flaws found at the same place are equal`() {
        // Given
        val expected = SaveFlaw.UnknownKind("save.log.1.events.0", "madeUp")

        // When
        val actual = SaveFlaw.UnknownKind("save.log.1.events.${0}", "made" + "Up")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flaw differs from one at another place of another kind version or system`() {
        // Given
        val others = mapOf(
            "another place" to (SaveFlaw.Malformed("save.seed") to SaveFlaw.Malformed("save.log")),
            "another kind" to (SaveFlaw.UnknownKind("save.log", "madeUp") to SaveFlaw.UnknownKind("save.log", "fooled")),
            "another kind's place" to (SaveFlaw.UnknownKind("save.log", "madeUp") to SaveFlaw.UnknownKind("save", "madeUp")),
            "a newer version" to (SaveFlaw.NewerFormat(2) to SaveFlaw.NewerFormat(3)),
            "an older version" to (SaveFlaw.UnknownFormat(0) to SaveFlaw.UnknownFormat(-1)),
            "another saved system" to (SaveFlaw.AnotherSystem(tarot, d6) to SaveFlaw.AnotherSystem(PluginId.of("dice"), d6)),
            "another reading system" to (SaveFlaw.AnotherSystem(tarot, d6) to SaveFlaw.AnotherSystem(tarot, PluginId.of("dice"))),
        )
        val expected = others.mapValues { false }

        // When
        val actual = others.mapValues { (_, flaws) -> flaws.first == flaws.second }

        // Then
        assertEquals(expected, actual)
    }
}
