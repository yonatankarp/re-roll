package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.ability.Ability
import kotlin.test.Test
import kotlin.test.assertEquals

// An older book's background, as the 2024 rules play one: an increase that goes to any ability.
class OlderBackgroundsTest {
    @Test
    fun `a background whose increase goes to any ability plays with all six`() {
        // Given
        val background = "{ id: 'a:background/b', name: B, abilities: [str, dex, con, int, wis, cha], skills: [], feat: 'srd52:feat/alert' }"
        val expected = Ability.entries.toSet()

        // When
        val actual = rulebookWith(mapOf("backgrounds/b.yaml" to fileOf(background))).background(id("a:background/b"))?.abilities

        // Then
        assertEquals(expected, actual)
    }
}
