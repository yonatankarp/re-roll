package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.DND_PLUGINS
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The check of the D&D plugins passes unless it finds something broken, telling and counting what is not played yet,
// and checks nothing when a root would read outside the storage.
class CheckPackProgramTest {
    @Test
    fun `a storage with nothing to find passes and says so`() {
        // Given
        val storage = aStorage()
        val expected = Checked(listOf("Checked 0 plugins: none", "0 issues", "0 not played yet: none"), emptyList(), 0)

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content not played yet is told and counted and passes`() {
        // Given
        val storage = aStorage().apply {
            resolve("$BOOKS/worlds/lore").createDirectories()
            resolve("$BOOKS/worlds/lore/plugin.yaml").writeText("id: lore\nkind: world\n")
        }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "0 issues", "1 not played yet: 1 world plugins"),
            listOf("[lore] $BOOKS/worlds/lore: world plugins are not played yet"),
            0,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a broken plugin is told and does not pass`() {
        // Given
        val storage = aStorage().apply {
            resolve("$DND_PLUGINS/rules/bad").createDirectories()
            resolve("$DND_PLUGINS/rules/bad/plugin.yaml").writeText("id: bad\n")
        }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "1 issues", "0 not played yet: none"),
            listOf("[bad] $DND_PLUGINS/rules/bad/plugin.yaml: kind: must be one of \"rules\", \"adventure\", \"world\""),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `books linked from outside the storage are told, not read, and the check does not pass`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath().apply {
            resolve("worlds/lore").createDirectories()
            resolve("worlds/lore/plugin.yaml").writeText("id: lore\nkind: world\n")
        }
        val storage = aStorage().apply { resolve(BOOKS).createSymbolicLinkPointingTo(elsewhere) }
        val expected = Checked(
            listOf("Checked 0 plugins: none", "0 issues", "0 not played yet: none"),
            listOf("books is a link outside this folder and is not read; clone it in instead (cp -c -R)"),
            1,
        )

        // When
        val actual = storage.checkPack(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a root that would read outside the storage checks nothing`() {
        // Given
        val storage = aStorage()
        val expected = Checked(emptyList(), listOf("path escapes storage root: ../elsewhere/rules"), 2)

        // When
        val actual = storage.checkPack(written = "../elsewhere")

        // Then
        assertEquals(expected, actual)
    }
}

/** What the check wrote to its two streams and the exit code it gave. */
private data class Checked(val out: List<String>, val err: List<String>, val code: Int)

/** A storage whose plugins hold nothing. */
private fun aStorage(): Path = Files.createTempDirectory("storage").toRealPath().also { it.resolve(DND_PLUGINS).createDirectories() }

/** The check of the plugins under this storage's roots, or the roots [written] in their place. */
private fun Path.checkPack(written: String?): Checked {
    val out = mutableListOf<String>()
    val err = mutableListOf<String>()
    val code = checkPack(this, written, out::add, err::add)
    return Checked(out, err, code)
}
