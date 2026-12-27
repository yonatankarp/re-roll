package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.aStorage
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `an adventure opened on two threads at once is set out once and both play at that table`() {
        // Given
        val source = aTaleAfterAPrologue().source("main", tables = WaitingTables())
        val opening = List(2) { Callable { source.tableOf("tale") } }
        val tale = LaidTable(PluginId.of("tale"), 1)
        val expected = listOf(tale, tale)

        // When
        val threads = Executors.newFixedThreadPool(2)
        val actual = try {
            threads.invokeAll(opening).map { it.get() }
        } finally {
            threads.shutdown()
        }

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
        val actual = storage.source("main", "extra").adventures().map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
