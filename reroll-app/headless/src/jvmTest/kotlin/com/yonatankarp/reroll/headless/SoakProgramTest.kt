package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.BOOKS
import com.yonatankarp.reroll.installed.DND_PLUGINS
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

// The soak in a few seeds: every shipped adventure played at random and with the tactics, each run that ended saved,
// taken up again and played again, and every scene entered; and an adventure that cannot be opened failing when the game
// ships it and only told when it is one of the books.
class SoakProgramTest {
    @Test
    fun `a few seeds of each shipped adventure end, load from their saves and replay the same, entering every scene`() {
        // Given
        val expected = Soaked(emptyList(), 0)

        // When
        val actual = repository.soaked(DND_PLUGINS, random = 20, smart = 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shipped adventure that cannot be opened fails the soak`() {
        // Given
        val storage = aStorageWithAnAdventureMissingItsRules(DND_PLUGINS)
        val missing = "  goblin-ambush: [goblin-ambush] missing plugin \"srd52\""
        val expected = Soaked(listOf(missing, missing), 1)

        // When
        val actual = storage.soaked(written = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure of the books that cannot be opened is told and passes`() {
        // Given
        val storage = aStorageWithAnAdventureMissingItsRules(BOOKS)
        val expected = Soaked(listOf("  goblin-ambush: [goblin-ambush] missing plugin \"srd52\""), 0)

        // When
        val actual = storage.soaked(written = null)

        // Then
        assertEquals(expected, actual)
    }
}

/** What the soak wrote to its error stream and the exit code it gave. */
private data class Soaked(val err: List<String>, val code: Int)

/** The goblin ambush's story, without the rules it needs, under [root] of a storage that holds nothing else. */
private fun aStorageWithAnAdventureMissingItsRules(root: String): Path {
    val storage = Files.createTempDirectory("storage").toRealPath()
    val adventure = repository.resolve("$DND_PLUGINS/adventures/goblin-ambush").toFile()
    adventure.listFiles { file -> file.extension == "yaml" }.orEmpty()
        .forEach { it.copyTo(storage.resolve("$root/adventures/goblin-ambush/${it.name}").toFile()) }
    storage.resolve(DND_PLUGINS).toFile().mkdirs()
    return storage
}

/** The soak over this storage's roots, or the roots [written] in their place, in [random] and [smart] runs. */
private fun Path.soaked(written: String?, random: Int = 1, smart: Int = 1): Soaked {
    val err = mutableListOf<String>()
    val code = soak(this, written, random, smart, book = 1, {}, err::add)
    return Soaked(err, code)
}
