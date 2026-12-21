package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import kotlin.io.path.createParentDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The entries of a book's rules as their files write them, read for its monsters' spells, or why they cannot be.
class WrittenEntriesTest {
    private val glow = "- { id: tome:spell/glow, name: Glow, level: 0, school: evocation, classes: [], castingTime: Action, " +
        "range: Touch, components: V, duration: instantaneous, text: A glow., automation: text }\n"

    // A rules plugin [id] requiring [requires], holding [files] by their paths in it.
    private fun aRulesPlugin(id: String, files: Map<String, String>, requires: List<String> = emptyList()): Map<String, String> {
        val required = requires.joinToString("") { "  - { plugin: $it, version: ^1 }\n" }
        val manifest = "id: $id\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\n" +
            (if (required.isEmpty()) "" else "requires:\n$required") + "distribution: shipped\n"
        return (files + ("plugin.yaml" to manifest)).mapKeys { (path) -> "plugins/rules/$id/$path" }
    }

    private fun aShelfOf(vararg plugins: Map<String, String>): Folders {
        val storage = createTempDirectory("written").toRealPath()
        for ((path, text) in plugins.flatMap { it.entries }) storage.resolve(path).createParentDirectories().writeText(text)
        return Folders(storage)
    }

    private fun read(shelf: Folders, plugin: String, vararg ids: String): Written =
        writtenEntries(shelf, listOf("plugins"), PluginId.of(plugin), ids.map { checkNotNull(ContentId.parse(it)) })

    private fun Written.told(): List<String> = when (this) {
        is Written.Read -> entries.map { (id, written) -> "$id ${(written["name"] as? Yaml.Text)?.text}" }
        is Written.Refused -> issues.map { "$it" }
    }

    @Test
    fun `a spell that plays as another is kept filled from it`() {
        // Given
        val shelf = aShelfOf(aRulesPlugin("tome", mapOf("spells/core.yaml" to glow + "- { id: tome:spell/echo, playsAs: tome:spell/glow }\n")))
        val expected = listOf("tome:spell/glow Glow", "tome:spell/echo Glow")

        // When
        val actual = read(shelf, "tome", "tome:spell/echo", "tome:spell/glow").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of a kind the rules do not play is passed over without a refusal`() {
        // Given
        val tables = "- { id: tome:table/omens, name: Omens, die: d4, columns: [Omen], rows: [{ min: 1, max: 4, cells: [Rain] }], source: Tome }\n"
        val shelf = aShelfOf(aRulesPlugin("tome", mapOf("spells/core.yaml" to glow, "tables/core.yaml" to tables)))
        val expected = listOf("tome:spell/glow Glow")

        // When
        val actual = read(shelf, "tome", "tome:spell/glow", "tome:table/omens").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rules that cannot be chosen are refused`() {
        // Given
        val shelf = aShelfOf(aRulesPlugin("tome", mapOf("spells/core.yaml" to glow), requires = listOf("absent")))
        val expected = 1

        // When
        val actual = (read(shelf, "tome") as? Written.Refused)?.issues?.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell of the rules with no entry as written is refused`() {
        // Given
        val shelf = aShelfOf(aRulesPlugin("tome", mapOf("spells/core.yaml" to glow)))
        val expected = listOf("[tome] no entry as its file writes it for tome:spell/dim")

        // When
        val actual = read(shelf, "tome", "tome:spell/glow", "tome:spell/dim").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rules whose spell file the reader refuses are refused`() {
        // Given
        val shelf = aShelfOf(aRulesPlugin("tome", mapOf("spells/core.yaml" to glow.replace("level: 0, ", ""))))
        val expected = listOf("tome" to "plugins/rules/tome/spells/core.yaml")

        // When
        val actual = (read(shelf, "tome", "tome:spell/glow") as? Written.Refused)?.issues?.map { it.plugin to it.file }

        // Then
        assertEquals(expected, actual)
    }
}
