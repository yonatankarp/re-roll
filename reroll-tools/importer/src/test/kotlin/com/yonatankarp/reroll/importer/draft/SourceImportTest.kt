package com.yonatankarp.reroll.importer.draft

import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A book's text drafted by a rule system's import kind.
class SourceImportTest {
    private fun aRequest(plugin: String, folder: String) = SourceRequest(
        createTempDirectory("books").toFile(), BestiarySystem(), plugin, folder, "", emptyList(), { null }, emptyMap(), AnsweringModel(emptyList()), { _, _ -> },
    )

    @Test
    fun `an unsafe plugin id or folder and a folder the system cannot import are refused`() {
        // Given
        val expected = listOf(
            "Invalid plugin id: \"Ashfall\"",
            "Invalid content folder: \"Monsters\"",
            "System fixture can't import \"monsters\" yet",
        )

        // When
        val actual = listOf("Ashfall" to "monsters", "ashfall-bestiary" to "Monsters", "ashfall-bestiary" to "monsters").map { (plugin, folder) ->
            assertFailsWith<IllegalArgumentException> { importSource(aRequest(plugin, folder)) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
