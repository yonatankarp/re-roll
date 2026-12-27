package com.yonatankarp.reroll.desktop

import kotlin.test.Test
import kotlin.test.assertEquals

// The line D&D's sheet shows under a hero's name, read part by part for a form or a printed page.
class DndHeadTest {
    @Test
    fun `a hero with no subclass is their species classes background and experience`() {
        // Given
        val expected = DndHead("Human", "Fighter 2", null, "Soldier", "300")

        // When
        val actual = DndHead.of("Human Fighter 2 · Soldier · Level 2, 300 XP")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass chosen stands between the classes and the background`() {
        // Given
        val expected = DndHead("Human", "Wizard 3", "Evoker", "Sage", "900")

        // When
        val actual = DndHead.of("Human Wizard 3 · Evoker · Sage · Level 3, 900 XP")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species of two words keeps both and a hero of two classes keeps both`() {
        // Given
        val expected = DndHead("Wood Elf", "Fighter 1 / Wizard 2", null, "Sage", "900")

        // When
        val actual = DndHead.of("Wood Elf Fighter 1 / Wizard 2 · Sage · Level 3, 900 XP")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that is not a hero's leaves every part blank`() {
        // Given
        val expected = DndHead(null, null, null, null, null)

        // When
        val actual = DndHead.of("Goblin boss")

        // Then
        assertEquals(expected, actual)
    }
}
