package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.CONTENT_ROOTS
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.test.Test
import kotlin.test.assertEquals

// The D&D bot tells of a books folder linked from elsewhere, which it cannot read, and never passes over it; a storage
// with no books at all, or roots written that leave them out, plays as ever and tells nothing.
class DndBotRootsTest {
    @Test
    fun `books linked from outside the storage are told and the bot does not pass`() {
        // Given
        val storage = aStorageWithLinkedBooks()
        val expected = Told(listOf("books is a link outside this folder and is not read; clone it in instead (cp -c -R)"), 1)

        // When
        val actual = storage.botRun(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a storage with no books tells nothing and passes`() {
        // Given
        val storage = Files.createTempDirectory("storage").toRealPath().also { it.resolve(DND_PLUGINS).createDirectories() }
        val expected = Told(emptyList(), 0)

        // When
        val actual = storage.botRun(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a storage that is no folder tells nothing of its roots`() {
        // Given
        val storage = Files.createTempDirectory("storage").toRealPath().resolve("nowhere")
        val expected = emptyList<String>()

        // When
        val actual = rootsOutside(Folders(storage), CONTENT_ROOTS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `roots written that leave the books out read nothing of them and tell nothing`() {
        // Given
        val storage = aStorageWithLinkedBooks()
        val expected = Told(emptyList(), 0)

        // When
        val actual = storage.botRun(written = DND_PLUGINS)

        // Then
        assertEquals(expected, actual)
    }
}

/** What the bot wrote to its error stream and the exit code it gave. */
private data class Told(val err: List<String>, val code: Int)

/** A storage whose plugins hold nothing and whose books are a link to a folder of adventures outside it. */
private fun aStorageWithLinkedBooks(): Path {
    val elsewhere = Files.createTempDirectory("elsewhere").toRealPath().also { it.resolve("adventures").createDirectories() }
    val storage = Files.createTempDirectory("storage").toRealPath()
    storage.resolve(DND_PLUGINS).createDirectories()
    storage.resolve(BOOKS).createSymbolicLinkPointingTo(elsewhere)
    return storage
}

/** One run of every adventure under this storage's roots, or the roots [written] in their place. */
private fun Path.botRun(written: String?): Told {
    val err = mutableListOf<String>()
    val code = dndBot(this, written, listOf("1"), {}, err::add)
    return Told(err, code)
}
