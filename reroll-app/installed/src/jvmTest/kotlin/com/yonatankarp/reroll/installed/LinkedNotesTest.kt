package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.port.input.library.SectionText
import com.yonatankarp.reroll.application.usecase.ReadSectionService
import com.yonatankarp.reroll.yaml.library.FolderLibrary
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Files
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// A link to a section's notes is the DM's alone: the player's drawer reads aloud through the same use case, and is
// given none of it.
class LinkedNotesTest {
    @Test
    fun `the notes a link names are read for the DM, and none of them aloud to the player`() {
        // Given
        val storage = Files.createTempDirectory("linked-notes").apply {
            resolve("books/rules").createDirectories()
            val book = mapOf(
                "index.json" to """{ "title": "Lore", "entries": [{ "path": ["Gate"], "file": "0001-gate.md" }] }""",
                "0001-gate.md" to "## Gate\n\n> [!read-aloud]\n> A door.\n\nThe door is a mimic.\n\n> A sidebar.\n",
            )
            for ((name, text) in book) resolve("books/library/lore/$name").createParentDirectories().writeText(text)
        }
        val expected = SectionText.Readable("## Gate\n\n\nThe door is a mimic.\n\n> A sidebar.") to emptyList<String>()

        // When
        val read = ReadSectionService(FolderLibrary(Folders(storage), CONTENT_ROOTS))
        val actual = now { read.read("lore", "0001-gate.md", "notes") to read.readAloud("lore", "0001-gate.md", "notes") }

        // Then
        assertEquals(expected, actual)
    }
}

// The result of a block that never waits.
private fun <T> now(block: suspend () -> T): T {
    var ended: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    return checkNotNull(ended).getOrThrow()
}
