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

    @Test
    fun `a version of an item another entry names is found by its id and not listed`() {
        // Given
        val shelf = aShelfOf(aTome(files = A_BLADE_GRANTED))
        val expected = listOf(contentId("tome:feat/gifted"), contentId("tome:item/blade-plus"), contentId("tome:spell/glow")) to
            "Blade, +2"

        // When
        val read = RulesRead.of(shelf, PLUGINS, TOME).read()
        val actual = read.ids to (read.entry(contentId("tome:item/blade-plus--2")) as? EquipmentEntry)?.item?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every file of a type not allowed in a plugin required is told, in order`() {
        // Given
        val shelf = aShelfOf(aTome(files = mapOf("run.sh" to "echo\n", "start.bat" to "echo\n")), aLore())
        val expected = listOf("plugins/rules/tome/run.sh", "plugins/rules/tome/start.bat")

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Refused)?.issues?.map { it.file }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ids of a table and a rule term are listed, as kinds the rules do not play`() {
        // Given
        val shelf = aShelfOf(aTome(files = A_TABLE_AND_A_TERM))
        val expected = listOf(contentId("tome:rule-term/omen"), contentId("tome:spell/glow"), contentId("tome:table/omens"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table is found by its id as an entry kept whole`() {
        // Given
        val shelf = aShelfOf(aTome(files = A_TABLE_AND_A_TERM))
        val expected = contentId("tome:table/omens")

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, TOME).read().entry(contentId("tome:table/omens")) as? UnplayedEntry)?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin requiring a world plugin is read with it, its lore unread`() {
        // Given
        val shelf = aShelfOf(aRealm(), aPlugin("tome", listOf("realm"), mapOf("spells/core.yaml" to GLOW)))
        val expected = listOf(contentId("tome:spell/glow"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin's rulings are left unread`() {
        // Given
        val shelf = aShelfOf(aTome(files = mapOf("rulings/core.yaml" to "- { id: tome:ruling/r, text: T }\n")))
        val expected = listOf(contentId("tome:spell/glow"))

        // When
        val actual = RulesRead.of(shelf, PLUGINS, TOME).read().ids

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin requiring one not installed is told as the game tells it`() {
        // Given
        val shelf = aShelfOf(aTome(), aLore(requires = "absent"))
        val expected = listOf(Issue("lore", null, "missing plugin \"absent\""))

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Unchosen)?.issues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin not chosen is told with what the scan found wrong with one it requires`() {
        // Given
        val shelf = aShelfOf(aTome(files = mapOf("run.sh" to "echo\n")), aPlugin("lore", listOf("tome", "absent"), mapOf("spells/core.yaml" to WHISPER)))
        val expected = listOf(
            Issue("lore", null, "missing plugin \"absent\""),
            Issue("tome", "plugins/rules/tome/run.sh", "file type is not allowed"),
        )

        // When
        val actual = (RulesRead.of(shelf, PLUGINS, LORE) as? RulesRead.Unchosen)?.issues

        // Then
        assertEquals(expected, actual)
    }
}
