package com.yonatankarp.reroll.installed

import com.yonatankarp.reroll.application.usecase.ReadSectionService
import com.yonatankarp.reroll.yaml.library.FolderLibrary
import com.yonatankarp.reroll.yaml.plugin.Folders
import java.nio.file.Files
import java.nio.file.Path
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.io.path.createDirectories
import kotlin.io.path.createParentDirectories
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// A player's book of the same name as a rules plugin that ships no library is still read aloud from, as the game reads
// it: through the library under the game's own roots.
class SameNameBookTest {
    @Test
    fun `a book that shares its name with a rules plugin shipping no library reads its marked box aloud`() {
        // Given
        val storage = Files.createTempDirectory("same-name").apply {
            resolve("books/rules/lore").createDirectories()
            write("books/rules/lore/plugin.yaml", "id: lore\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\n")
            write("books/library/lore/index.json", """{ "title": "Lore", "entries": [{ "path": ["Gate"], "file": "0001-gate.md" }] }""")
            write("books/library/lore/0001-gate.md", "## Gate\n\n> [!read-aloud]\n> A door.\n\n> Bars.\n")
        }
        val expected = listOf("A door.")

        // When
        val actual = now { ReadSectionService(FolderLibrary(Folders(storage), CONTENT_ROOTS)).readAloud("lore", "0001-gate.md") }

        // Then
        assertEquals(expected, actual)
    }

    private fun Path.write(file: String, text: String) {
        resolve(file).createParentDirectories().writeText(text)
    }
}

// The result of a block that never waits.
private fun <T> now(block: suspend () -> T): T {
    var ended: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { ended = it })
    return checkNotNull(ended).getOrThrow()
}
