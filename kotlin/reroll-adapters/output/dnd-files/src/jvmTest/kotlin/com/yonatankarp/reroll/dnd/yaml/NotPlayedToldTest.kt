package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// What an entry leaves unplayed reaches the run's list of what is left to play, placed in its file at its item.
class NotPlayedToldTest {
    private fun toldIn(file: String) = shippedContent.notPlayed
        .filter { it.plugin == PluginId.of("srd52") && it.file == "plugins/rules/srd52/$file" }
        .map { "${it.at}: ${it.piece}" }

    @Test
    fun `a piece of a class is told at its item of its file`() {
        // Given
        val expected = "0.swaps: swaps"

        // When
        val actual = toldIn("classes/wizard.yaml").first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of a kind the rules do not play is told whole by its kind at its item`() {
        // Given
        val expected = listOf("0: condition", "1: condition")

        // When
        val actual = toldIn("conditions/core.yaml").take(2)

        // Then
        assertEquals(expected, actual)
    }
}
