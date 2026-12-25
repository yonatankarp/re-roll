package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.NarrationClip
import com.yonatankarp.reroll.tools.narration.readNarrationIndex
import com.yonatankarp.reroll.tools.narration.runNarrate
import com.yonatankarp.reroll.tools.narration.writtenIndex
import com.yonatankarp.reroll.yaml.adventure.textHash
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class NarrationFilesTest {
    private val repository = createTempDirectory("narrate")

    private fun files(): Map<Path, String> = repository.toFile().walk()
        .map { it.toPath() }
        .filter { it.isRegularFile() }
        .associateWith { it.readText() }

    @Test
    fun `a book adventure's clips are named for their texts and nothing is written outside its folder`() {
        val root = repository.resolve("books/adventures/x").createDirectories()
        root.resolve("plugin.yaml").writeText("id: x\n")
        root.resolve("scenes.yaml").writeText("- id: a\n  text: First.\n- id: b\n  text: Second.\n  textVariants:\n    - when: { kind: flag, flag: f }\n      text: Third.\n")
        val before = files()

        val code = runNarrate(listOf("x"), repository, { _, _ -> FloatArray(24000) }, { _, out -> out.writeText("OggS OpusHead") }, {}, {})

        val written = files().filter { (path, content) -> before[path] != content }.keys
        assertEquals(0, code)
        assertTrue(written.all { it.startsWith(root) }, "$written")
        val clips = listOf("First.", "Second.", "Third.").map { "af_heart/${textHash(it)}.ogg" }
        val folder = root.resolve("narration")
        assertEquals((clips + "index.yaml").map(folder::resolve).toSet(), written)
        assertEquals(clips.toSet(), readNarrationIndex(folder.resolve("index.yaml")).keys)
    }

    @Test
    fun `an index reads back as it was written`() {
        val clips = mapOf("af_heart/0a.ogg" to NarrationClip("a", "af_heart", 1.5, "Kokoro-82M"), "bm_george/0b.mp3" to NarrationClip("b", "bm_george", 2.0, "Elder-1"))
        val file = repository.resolve("index.yaml")

        for (index in listOf(clips, emptyMap())) {
            file.writeText(writtenIndex(index))

            assertEquals(index, readNarrationIndex(file))
        }
    }

    @Test
    fun `a clip that isn't named for a hash is refused`() {
        val file = repository.resolve("index.yaml")
        file.writeText(writtenIndex(mapOf("af_heart/road.ogg" to NarrationClip("a", "af_heart", 1.0, "Kokoro-82M"))))

        assertFailsWith<ToolError> { readNarrationIndex(file) }
    }

    @Test
    fun `a clip whose index names no model is refused`() {
        val file = repository.resolve("index.yaml")
        file.writeText("version: 1\nclips:\n  af_heart/0a.ogg: {scene: a, voice: af_heart, seconds: 1}\n")

        assertEquals("$file lists af_heart/0a.ogg with no model", assertFailsWith<ToolError> { readNarrationIndex(file) }.message)
    }
}
