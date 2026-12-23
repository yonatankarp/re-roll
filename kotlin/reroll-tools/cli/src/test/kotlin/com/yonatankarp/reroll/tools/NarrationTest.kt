package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.ClipEncoder
import com.yonatankarp.reroll.tools.narration.FfmpegOpusEncoder
import com.yonatankarp.reroll.tools.narration.ModelFile
import com.yonatankarp.reroll.tools.narration.ModelFiles
import com.yonatankarp.reroll.tools.narration.readNarrationIndex
import com.yonatankarp.reroll.tools.narration.runNarrate
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NarrationTest {
    private val repository = createTempDirectory("narrate")
    private val root = repository.resolve("books/adventures/x").createDirectories()
    private val folder = root.resolve("narration")
    private val said = mutableListOf<String>()
    private val stub = ClipEncoder { _, out -> out.writeText("OggS OpusHead") }

    init {
        root.resolve("plugin.yaml").writeText("id: x\n")
        scenes("First.")
    }

    private fun scenes(first: String) = root.resolve("scenes.yaml")
        .writeText("- id: a\n  text: $first\n- id: b\n  text: Second.\n  textVariants:\n    - when: { kind: flag, flag: f }\n      text: Third.\n")

    private fun narrate(vararg args: String, encoder: ClipEncoder = stub) =
        runNarrate(args.toList(), repository, { _, _ -> FloatArray(24000) { 0.5f } }, encoder, said::add, said::add)

    private fun clips() = readNarrationIndex(folder.resolve("index.yaml"))

    @Test
    fun `clips are made once, then only for what changed, and mp3s and other voices are left alone`() {
        folder.resolve("af_heart").createDirectories().resolve("0a.mp3").writeText("old")
        folder.resolve("bm_george").createDirectories().resolve("0b.mp3").writeText("other")
        folder.resolve("index.yaml").writeText(
            "version: 1\nclips:\n  af_heart/0a.mp3: {scene: a, voice: af_heart, seconds: 1}\n" +
                "  bm_george/0b.mp3: {scene: a, voice: bm_george, seconds: 1}\n",
        )

        assertEquals(0, narrate("x"))
        assertEquals(5, clips().size)
        assertTrue(clips().keys.all { folder.resolve(it).exists() })
        assertTrue("af_heart/0a.mp3" in clips())
        assertEquals(1.0, clips().entries.first { it.key.endsWith(".ogg") }.value.seconds)

        narrate("x")
        assertTrue("x, af_heart: 0 to read, 3 unchanged, 0 stale" in said)

        scenes("Changed.")
        narrate("x")
        assertTrue("x, af_heart: 1 to read, 2 unchanged, 1 stale" in said)
    }

    @Test
    fun `a missing ffmpeg is named and the clips made before it stay listed`() {
        var calls = 0
        val failing = ClipEncoder { samples, out ->
            if (calls++ == 0) stub.encode(samples, out) else FfmpegOpusEncoder("no-such-ffmpeg").encode(samples, out)
        }

        assertEquals(1, narrate("x", encoder = failing))
        assertTrue(said.last().startsWith("ffmpeg is needed"), said.last())
        assertEquals(1, clips().size)
    }

    @Test
    fun `a key that leaves the folder deletes nothing`() {
        val sentinel = root.resolve("escape.ogg").also { it.writeText("keep") }
        folder.createDirectories().resolve("index.yaml")
            .writeText("version: 1\nclips:\n  ../escape.ogg: {scene: a, voice: af_heart, seconds: 1}\n")

        assertEquals(1, narrate("x"))
        assertTrue(sentinel.exists())
    }

    @Test
    fun `no adventure lists them, and an unknown voice writes nothing`() {
        assertEquals(0, narrate())
        assertEquals("Adventures: x", said.first())
        assertEquals(1, narrate("x", "--voice=xx_none"))
        assertEquals("Unknown voice xx_none", said.last())
        assertFalse(folder.exists())
    }

    @Test
    fun `a cached model file that doesn't match is fetched again, and a bad download fails`() {
        val cache: Path = createTempDirectory("cache")
        cache.resolve("m.bin").writeText("broken")
        // The SHA-256 of "abc".
        val file = ModelFile("m.bin", "u", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")

        ModelFiles(cache, said::add) { "abc".toByteArray() }.ensure(file)
        assertEquals("abc", cache.resolve("m.bin").readText())
        ModelFiles(cache, said::add) { error("A good copy isn't fetched") }.ensure(file)
        assertFailsWith<ToolError> { ModelFiles(createTempDirectory("c"), said::add) { "no".toByteArray() }.ensure(file) }
    }
}
