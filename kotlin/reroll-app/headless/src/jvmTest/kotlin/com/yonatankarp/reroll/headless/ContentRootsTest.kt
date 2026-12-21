package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.contentRoots
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// The roots the bot reads its adventures from: the shipped plugins and the books beside them, or those written in their
// place; a root that is no folder holds nothing, so a storage without books lists the shipped adventures alone.
class ContentRootsTest {
    @Test
    fun `the books beside the shipped plugins are read when no roots are written`() {
        // Given
        val storage = aStorage(DND_PLUGINS to "goblin-ambush", BOOKS to "haunted-house")
        val expected = listOf("goblin-ambush", "haunted-house")

        // When
        val actual = storage.adventuresUnder(contentRoots(null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a storage with no books lists the shipped adventures alone`() {
        // Given
        val storage = aStorage(DND_PLUGINS to "goblin-ambush")
        val expected = listOf("goblin-ambush")

        // When
        val actual = storage.adventuresUnder(contentRoots(null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roots written replace the shipped plugins and the books`() {
        // Given
        val storage = aStorage(DND_PLUGINS to "goblin-ambush", BOOKS to "haunted-house")
        val expected = listOf("goblin-ambush")

        // When
        val actual = storage.adventuresUnder(contentRoots(DND_PLUGINS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every root written is read in the order written and one that is no folder holds nothing`() {
        // Given
        val storage = aStorage(DND_PLUGINS to "goblin-ambush", "elsewhere" to "haunted-house")
        val expected = listOf("goblin-ambush", "haunted-house")

        // When
        val actual = storage.adventuresUnder(contentRoots("$DND_PLUGINS,nowhere,elsewhere"))

        // Then
        assertEquals(expected, actual)
    }
}

/**
 * A storage whose d6 rules are under the shipped plugins and each of whose d6 [adventures] is under the root it is
 * paired with.
 */
private fun aStorage(vararg adventures: Pair<String, String>): Path {
    val storage = Files.createTempDirectory("storage").toRealPath()
    repository.resolve("$D6_PACKS/rules").toFile().copyRecursively(storage.resolve("$DND_PLUGINS/rules").toFile())
    for ((root, adventure) in adventures) {
        repository.resolve("$D6_PACKS/adventures/$adventure").toFile()
            .copyRecursively(storage.resolve("$root/adventures/$adventure").toFile())
    }
    return storage
}

/** The ids of the adventures listed under [roots], in the order they are read. */
private fun Path.adventuresUnder(roots: List<String>): List<String> = d6Adventures(this, roots).adventures().map { it.id.value }
