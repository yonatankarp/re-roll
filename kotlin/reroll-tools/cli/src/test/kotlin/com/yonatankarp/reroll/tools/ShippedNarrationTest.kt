package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.narratedTexts
import com.yonatankarp.reroll.tools.narration.readNarrationIndex
import com.yonatankarp.reroll.tools.narration.runNarrate
import com.yonatankarp.reroll.yaml.adventure.textHash
import java.nio.file.Path
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.copyToRecursively
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

// The shipped adventures, copied, so the tool runs on what ships and changes nothing in the repository.
@OptIn(ExperimentalPathApi::class)
class ShippedNarrationTest {
    private val shipped = Path.of(System.getProperty("user.dir")).toAbsolutePath().let { generateSequence(it) { p -> p.parent } }
        .first { it.resolve("plugins/adventures").toFile().isDirectory }.resolve("plugins/adventures")

    @Test
    fun `the Ogg clips U5 made of the shipped adventures are listed with their lengths and never read again`() {
        for (adventure in listOf("haunted-house", "goblin-ambush")) {
            val repository = createTempDirectory("shipped")
            val root = repository.resolve("plugins/adventures/$adventure").also { it.parent.createDirectories() }
            shipped.resolve(adventure).copyToRecursively(root, followLinks = false)
            val folder = root.resolve("narration")
            val before = folder.resolve("af_heart").listDirectoryEntries("*.ogg").associate { it.name to it.readBytes() }
            val mp3s = readNarrationIndex(folder.resolve("index.yaml"))
            val said = mutableListOf<String>()

            val code = runNarrate(listOf(adventure), repository, { _, _ -> fail("Nothing is read again") }, { _, _ -> fail("Nothing is encoded") }, said::add, said::add)

            assertEquals(0, code, "$said")
            assertTrue("$adventure, af_heart: 0 to read, ${before.size} unchanged, 0 stale" in said, "$said")
            val clips = readNarrationIndex(folder.resolve("index.yaml"))
            // Each text the game would look a reading up for, under the name it would look for.
            val wanted = narratedTexts(root).map { "af_heart/${textHash(it.text)}.ogg" }.toSet()
            assertEquals(wanted, clips.keys.filter { it.endsWith(".ogg") }.toSet())
            assertEquals(wanted.map { it.removePrefix("af_heart/") }.toSet(), before.keys)
            for (ogg in wanted) assertEquals(mp3s.getValue(ogg.replace(".ogg", ".mp3")).seconds, clips.getValue(ogg).seconds)
            for ((name, bytes) in before) assertContentEquals(bytes, folder.resolve("af_heart/$name").readBytes())
            assertEquals(mp3s, clips.filterKeys { it.endsWith(".mp3") })
        }
    }
}
