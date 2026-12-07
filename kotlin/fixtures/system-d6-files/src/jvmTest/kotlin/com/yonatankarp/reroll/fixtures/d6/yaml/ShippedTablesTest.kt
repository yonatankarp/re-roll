package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

private fun content(id: String) = requireNotNull(ContentId.parse(id))

// The d6 packs as they ship, opened through d6's own files: each of their adventures is set out at a table of d6.
class ShippedTablesTest {
    @Test
    fun `the adventures the d6 packs ship open each at its table`() {
        // Given
        val tables = D6Tables()
        val source = d6Adventures(repository, PACKS, tables = tables)
        val shipped = listOf("goblin-ambush", "haunted-house")
        val expected = listOf(true, true) to listOf(
            listOf(content("d6-base:foe/goblin"), content("goblin-ambush:foe/chief")),
            listOf(content("d6-base:foe/ghost")),
        )

        // When
        val opened = shipped.map { source.open(PluginId.of(it)) is Opened.Ready }
        val actual = opened to tables.adventures.map { it.references }

        // Then
        assertEquals(expected, actual)
    }

}
