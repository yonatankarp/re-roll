package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class SaveNameTest {
    @Test
    fun `two names of one adventures save that say the same are equal`() {
        // Given
        val expected = SaveName(LIGHTHOUSE, "kept")

        // When
        val actual = SaveName(PluginId.of("lighthouse"), "kept")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name differs from the same name among another adventures saves`() {
        // Given
        val expected = SaveName(LIGHTHOUSE, "kept")

        // When
        val actual = SaveName(GOBLIN_AMBUSH, "kept")

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a name differs from another among the same adventures saves`() {
        // Given
        val expected = SaveName(LIGHTHOUSE, "kept")

        // When
        val actual = SaveName(LIGHTHOUSE, "stairs")

        // Then
        assertNotEquals(expected, actual)
    }
}
