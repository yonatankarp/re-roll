package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.content.Content
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The adventure a beside the SRD as it ships, the SRD holding one more file at [file] of its own folder. */
private fun withSrdFile(file: String) = aShelf().also { storage ->
    val path = storage.resolve("plugins/rules/srd52/$file")
    path.parent.createDirectories()
    path.writeText("- { id: 'srd52:x/made-up', name: Made Up, text: T }\n")
}

/** What a run of the adventure a is refused for, by message, or none when it reads. */
private fun refusalsWith(file: String): List<String> = when (val read = withSrdFile(file).content()) {
    is Content.Read -> emptyList()
    is Content.Refused -> read.issues.map { it.message }
}

// A rules plugin's folder of a kind no rule reads yet, a glossary's among them, is left out of a run, as checkPack
// tells it not played yet, so the book still opens; a folder of no kind D&D knows still refuses it, and so does an
// adventure's own folder of a kind not played yet, deliberately, as an adventure plays its own content.
class UnplayedFolderRunTest {
    @Test
    fun `a glossary folder of a book that is no glossary book leaves the run reading`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = refusalsWith("creature-types/made-up.yaml")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every folder of a kind not played yet leaves the run reading`() {
        // Given
        val expected = UNPLAYED_KINDS.keys.associateWith { emptyList<String>() }

        // When
        val actual = UNPLAYED_KINDS.keys.associateWith { refusalsWith("$it/made-up.yaml") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder of no kind D&D knows still refuses the run`() {
        // Given
        val expected = listOf("unknown content folder \"made-up-things\" for system dnd5.5e")

        // When
        val actual = refusalsWith("made-up-things/made-up.yaml")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's own folder of a kind not played yet still refuses its run`() {
        // Given
        val expected = listOf("unknown content folder \"tables\" for system dnd5.5e")

        // When
        val actual = when (val read = aShelf(mapOf("tables/made-up.yaml" to "- { id: 'a:table/made-up', name: Made Up, text: T }\n")).content()) {
            is Content.Read -> emptyList()
            is Content.Refused -> read.issues.map { it.message }
        }

        // Then
        assertEquals(expected, actual)
    }
}
