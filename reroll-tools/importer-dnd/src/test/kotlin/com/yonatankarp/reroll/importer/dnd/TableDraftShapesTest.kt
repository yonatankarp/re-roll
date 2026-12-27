package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.UNREAD_KINDS
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.test.Test
import kotlin.test.assertEquals

// Every entry a table parser drafts from a page is one its kind's reader takes, so an approved draft loads.
class TableDraftShapesTest {
    @Test
    fun `each table lookup bastion trap hazard poison and budget drafted from the pages has its kind's shape`() {
        // Given
        val pages = listOf("ember-tables", "ember-dangers", "ember-untitled")
        val folders = listOf("tables", "lookups", "bastions", "traps", "hazards", "poisons", "budgets")
        val expected = emptyList<String>()

        // When
        val actual = pages.flatMap { page ->
            folders.flatMap { folder ->
                TablesPage.yaml(page, folder).flatMap { draft ->
                    when (val read = UNREAD_KINDS.getValue(folder).entry(requireNotNull(readYaml(draft)))) {
                        is Decoded.Read -> emptyList()
                        is Decoded.Refused -> read.flaws.map { "$page $folder: ${it.message}" }
                    }
                }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pages draft some of every kind`() {
        // Given
        val folders = listOf("tables", "lookups", "bastions", "traps", "hazards", "poisons", "budgets")
        val expected = folders

        // When
        val actual = folders.filter { folder -> listOf("ember-tables", "ember-dangers").any { TablesPage.yaml(it, folder).isNotEmpty() } }

        // Then
        assertEquals(expected, actual)
    }
}
