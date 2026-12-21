package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import kotlin.test.Test
import kotlin.test.assertEquals

// A rules plugin is read with every plugin it requires, as a run of it would be read, with no adventure played.
class RulesReadTest {
    @Test
    fun `a rules plugin is read with the plugin it requires, the ids of both ranked by id`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = listOf(contentId("lore:spell/whisper"), contentId("tome:spell/glow"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, LORE).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell of the plugin required is found by its id as the rules read it`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = "Glow" to Spell.Level.of(0)

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE).read().entry(contentId("tome:spell/glow")) as? SpellEntry)
            ?.let { it.name to it.level }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell whose file writes no ritual tag is read as no ritual`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = false

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE).read().entry(contentId("tome:spell/glow")) as? SpellEntry)
            ?.ritual

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id no plugin read holds finds no entry`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore())
        val expected = null

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().entry(contentId("lore:spell/whisper"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure installed on the rules is not read with them`() {
        // Given
        val shelf = aShelfOf(aTome(), anAdventureOnTheTome())
        val expected = listOf(contentId("tome:spell/glow"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin requiring one not installed is not chosen, the plugin missing found`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore(requires = "absent"))
        val expected = listOf(Selection.Finding.Missing(LORE, PluginId.of("absent")))

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Unchosen)?.findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin required that holds a file of a type not allowed is refused for it`() {
        // Given
        val shelf = aShelfOf(aTome(files = mapOf("run.sh" to "echo\n")), aLore())
        val expected = listOf(Issue("tome", "plugins/rules/tome/run.sh", "file type is not allowed"))

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Refused)?.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell of the plugin required that names no level is refused in its file`() {
        // Given
        val shelf = aShelfOf(aTome(spells = GLOW.replace("level: 0, ", "")), aLore())
        val expected = listOf("tome" to "plugins/rules/tome/spells/core.yaml")

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Refused)?.issues?.map { it.plugin to it.file }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin not required is not refused for a file of a type not allowed`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore(), aPlugin("stray", files = mapOf("run.sh" to "echo\n")))
        val expected = listOf(contentId("lore:spell/whisper"), contentId("tome:spell/glow"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, LORE).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin required is refused for a file of a type not allowed before its spells`() {
        // Given
        val shelf = aShelfOf(aTome(spells = GLOW.replace("level: 0, ", ""), files = mapOf("run.sh" to "echo\n")), aLore())
        val expected = listOf("plugins/rules/tome/run.sh", "plugins/rules/tome/spells/core.yaml")

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Refused)?.issues?.map { it.file }

        // Then
        assertEquals(expected, actual)
    }
}
