package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.adventure.D6Entries
import com.yonatankarp.reroll.yaml.adventure.D6Story
import com.yonatankarp.reroll.yaml.plugin.aStorage
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

private fun content(id: String) = requireNotNull(ContentId.parse(id))

// An adventure that opens is handed, with its id, to be set out at its table, once: every run of it is played at
// that table. One that does not open is set out at none, and is read again when it is opened again.
class OpenTablesTest {
    // The tale requires the prologue, an adventure too, and names a foe of its own; each starts at a scene of its own.
    private fun aTaleAfterAPrologue() = aStorage {
        manifest("main/adventures/prologue")
        story("main/adventures/prologue")
        manifest("main/adventures/tale", requires = listOf("prologue" to "^1"))
        story("main/adventures/tale", start = "begin")
        file("main/adventures/tale/encounters.yaml", "- { id: e, foes: [tale:foe/x] }\n")
        file("main/adventures/tale/foes/a.yaml", "- { id: tale:foe/x }\n")
    }

    @Test
    fun `the adventure asked for is handed to be set out and not one it requires`() {
        // Given
        val tables = Tables()
        val source = aTaleAfterAPrologue().source("main", tables = tables)
        val expected = LaidTable(PluginId.of("tale"), 1) to listOf(listOf(content("tale:foe/x")))

        // When
        val actual = source.tableOf("tale") to tables.handed.map { it.references }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure is set out once however often it is opened`() {
        // Given
        val source = aTaleAfterAPrologue().source("main")
        val tale = LaidTable(PluginId.of("tale"), 1)
        val expected = listOf(tale, tale)

        // When
        val actual = List(2) { source.tableOf("tale") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each adventure is set out at a table of its own`() {
        // Given
        val source = aTaleAfterAPrologue().source("main")
        val tale = LaidTable(PluginId.of("tale"), 1)
        val expected = listOf(tale, LaidTable(PluginId.of("prologue"), 2), tale)

        // When
        val actual = listOf("tale", "prologue", "tale").map { source.tableOf(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure that does not open is set out at no table and is read again when it is opened again`() {
        // Given
        val storage = aStorage {
            manifest("main/adventures/tale")
            story("main/adventures/tale")
            file("main/adventures/tale/scenes.yaml", "x: 1\n")
        }
        val source = storage.source("main")
        val expected = listOf(null, LaidTable(PluginId.of("tale"), 1))

        // When
        val refused = source.tableOf("tale")
        storage.story("main/adventures/tale")
        val actual = listOf(refused, source.tableOf("tale"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures there are are listed each once in the order the scan met them`() {
        // Given
        val storage = aStorage {
            listOf("main/adventures/tale", "main/rules/keep", "extra/adventures/prologue", "extra/adventures/tale")
                .forEach { manifest(it) }
            manifest("extra/rules/zeta")
        }
        val expected = listOf("tale", "prologue").map(PluginId::of)

        // When
        val actual = storage.source("main", "extra").adventures()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures the d6 packs ship open each at its table`() {
        // Given
        val tables = Tables()
        val source = YamlContentSource(
            repository, listOf("tests/fixtures"), D6System.definition, D6Entries(), D6Story(), tables,
        )
        val shipped = listOf("goblin-ambush", "haunted-house")
        val expected = shipped.mapIndexed { place, id -> LaidTable(PluginId.of(id), place + 1) } to listOf(
            listOf(content("d6-base:foe/goblin"), content("goblin-ambush:foe/chief")),
            listOf(content("d6-base:foe/ghost")),
        )

        // When
        val actual = shipped.map { source.tableOf(it) } to tables.handed.map { it.references }

        // Then
        assertEquals(expected, actual)
    }
}
