package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// The SRD 5.2 as it ships, read on its own as a tool that writes content reads it.
class ShippedRulesReadTest {
    private val srd by lazy { RulesRead.of(Folders(SRD52.parent.parent.parent), PLUGINS, PluginId.of("srd52")).read() }

    @Test
    fun `every id the srd writes is read, by id`() {
        // Given
        val expected = SRD52.listDirectoryEntries().filter { it.isDirectory() }.flatMap { shippedIds(it.name) }
            .sortedBy { "$it" }

        // When
        val actual = srd.ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fireball is read by its id as the rules read it`() {
        // Given
        val expected = listOf("Fireball", Spell.Level.of(3), false, "evocation", "Action", "150 feet")

        // When
        val actual = (srd.entry(contentId("srd52:spell/fireball")) as? SpellEntry)
            ?.let { listOf(it.name, it.level, it.ritual, it.school, it.castingTime, it.range) }

        // Then
        assertEquals(expected, actual)
    }
}
