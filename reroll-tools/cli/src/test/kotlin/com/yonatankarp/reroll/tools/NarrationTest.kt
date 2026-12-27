package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.ClipEncoder
import com.yonatankarp.reroll.tools.narration.FfmpegOpusEncoder
import com.yonatankarp.reroll.tools.narration.ModelFile
import com.yonatankarp.reroll.tools.narration.ModelFiles
import com.yonatankarp.reroll.tools.narration.NARRATION_MODEL
import com.yonatankarp.reroll.tools.narration.NarrationClip
import com.yonatankarp.reroll.tools.narration.SpeechSynthesizer
import com.yonatankarp.reroll.tools.narration.readNarrationIndex
import com.yonatankarp.reroll.tools.narration.runNarrate
import com.yonatankarp.reroll.yaml.adventure.textHash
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

    private val read = mutableListOf<String>()

    private fun narrate(vararg args: String, encoder: ClipEncoder = stub) =
        runNarrate(args.toList(), repository, { text, voice ->
            read += "$voice: $text"
            FloatArray(24000) { 0.5f }
        }, encoder, said::add, said::add)

    private fun oggOf(text: String) = "af_heart/${textHash(text)}.ogg"

    private fun mp3Of(text: String) = "af_heart/${textHash(text)}.mp3"

    /** The index lists [text]'s `.mp3` alone, read by an older model, and its Ogg clip is on disk only where [withOgg] says. */
    private fun anMp3Listed(text: String, withOgg: Boolean) {
        folder.resolve("af_heart").createDirectories()
        folder.resolve(mp3Of(text)).writeText("old")
        if (withOgg) folder.resolve(oggOf(text)).writeText("OggS OpusHead")
        folder.resolve("index.yaml").writeText("version: 1\nclips:\n  ${mp3Of(text)}: {scene: a, voice: af_heart, seconds: 9, model: $olderModel}\n")
    }

    // A model an older clip was read by, not the one the narrator reads with now.
    private val olderModel = "Elder-1"

    private fun counts() = said.filter { "to read" in it || "listed now" in it }

    private fun clips() = readNarrationIndex(folder.resolve("index.yaml"))

    @Test
    fun `clips are made once, then only for what changed, and mp3s and other voices are left alone`() {
        folder.resolve("af_heart").createDirectories().resolve("0a.mp3").writeText("old")
        folder.resolve("bm_george").createDirectories().resolve("0b.mp3").writeText("other")
        folder.resolve("index.yaml").writeText(
            "version: 1\nclips:\n  af_heart/0a.mp3: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n" +
                "  bm_george/0b.mp3: {scene: a, voice: bm_george, seconds: 1, model: Kokoro-82M}\n",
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
            .writeText("version: 1\nclips:\n  ../escape.ogg: {scene: a, voice: af_heart, seconds: 1, model: Kokoro-82M}\n")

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

    @Test
    fun `each scene goes to the voice port as it is said at the table`() {
        // Given
        scenes("Roll 2d6.")
        val expected = listOf("af_heart: Roll 2 D 6.", "af_heart: Second.", "af_heart: Third.")

        // When
        narrate("x")
        val actual = read.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an mp3 listed with no Ogg clip beside it is read, never listed`() {
        // Given
        anMp3Listed("First.", withOgg = false)
        val expected = listOf("x, af_heart: 3 to read, 0 unchanged, 0 stale")
        val expectedSeconds = 1.0

        // When
        narrate("x")
        val actual = counts()
        val actualSeconds = clips().getValue(oggOf("First.")).seconds

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedSeconds, actualSeconds)
    }

    @Test
    fun `an Ogg clip listed beside an mp3 keeps the model the mp3 was read by`() {
        // Given
        anMp3Listed("First.", withOgg = true)
        val expected = olderModel

        // When
        narrate("x")
        val actual = clips().getValue(oggOf("First.")).model

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clip read now records the model that read it`() {
        // Given
        val expected = NARRATION_MODEL

        // When
        narrate("x")
        val actual = clips().getValue(oggOf("Second.")).model

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the Ogg clip beside an mp3 goes when its text changes, and the mp3 stays`() {
        // Given
        anMp3Listed("Old first.", withOgg = true)
        val oldClip = folder.resolve(oggOf("Old first."))
        val expected = listOf("x, af_heart: 3 to read, 0 unchanged, 1 stale")
        val expectedMp3s = setOf(mp3Of("Old first."))

        // When
        narrate("x")
        val actual = counts()
        val actualMp3s = clips().keys.filter { it.endsWith(".mp3") }.toSet()
        val actualKept = oldClip.exists()

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedMp3s, actualMp3s)
        assertFalse(actualKept)
    }

    private fun files(at: Path) = at.toFile().walk().filter { it.isFile }.associate { it.path to it.readText() }

    private fun readInto(log: MutableList<String>) = SpeechSynthesizer { text, voice -> FloatArray(24000) { 0.5f }.also { log += "$voice: $text" } }

    private val expectedReads = listOf("af_heart: First.", "af_heart: Second.", "af_heart: Third.")

    private val expectedClips = mapOf(
        oggOf("First.") to NarrationClip("a", "af_heart", 1.0, NARRATION_MODEL),
        oggOf("Second.") to NarrationClip("b", "af_heart", 1.0, NARRATION_MODEL),
        oggOf("Third.") to NarrationClip("b", "af_heart", 1.0, NARRATION_MODEL),
    )

    @Test
    fun `a run with --root and --out reads the same scenes and writes nothing outside the out folder`() {
        // Given: the tool runs somewhere else, told where the adventures are and where to write
        val elsewhere = createTempDirectory("cwd")
        val scratch = createTempDirectory("out")
        val expectedCode = 0
        val expectedFiles = files(repository) + files(elsewhere)
        val expectedOnDisk = true
        val actualRead = mutableListOf<String>()

        // When
        val actualCode = runNarrate(listOf("x", "--root=$repository", "--out=$scratch"), elsewhere, readInto(actualRead), stub, said::add, said::add)
        val actualFiles = files(repository) + files(elsewhere)
        val actualClips = readNarrationIndex(scratch.resolve("x/index.yaml"))
        val actualOnDisk = actualClips.keys.all { scratch.resolve("x/$it").exists() }

        // Then
        assertEquals(expectedCode, actualCode)
        assertEquals(expectedReads, actualRead)
        assertEquals(expectedFiles, actualFiles)
        assertEquals(expectedClips, actualClips)
        assertEquals(expectedOnDisk, actualOnDisk)
    }

    @Test
    fun `a relative --out is taken from the repository, not the working directory`() {
        // Given
        val expectedCode = 0
        val expectedIndex = repository.resolve("scratch/x/index.yaml")

        // When
        val actualCode = runNarrate(listOf("x", "--out=scratch"), repository, readInto(mutableListOf()), stub, said::add, said::add)
        val actualClips = if (expectedIndex.exists()) readNarrationIndex(expectedIndex) else emptyMap()

        // Then
        assertEquals(expectedCode, actualCode)
        assertEquals(expectedClips, actualClips)
    }

    @Test
    fun `an unknown flag is refused with the usage`() {
        // Given
        val expectedCode = 1
        val expectedUsage = true
        val expectedWritten = false

        // When
        val actualCode = narrate("x", "--outt=y")
        val actualUsage = said.last().startsWith("Usage:")
        val actualWritten = folder.exists()

        // Then
        assertEquals(expectedCode, actualCode)
        assertEquals(expectedUsage, actualUsage)
        assertEquals(expectedWritten, actualWritten)
    }

    @Test
    fun `an empty text is neither read nor counted`() {
        // Given
        root.resolve("scenes.yaml").writeText(
            "- id: a\n  text: ''\n  textVariants:\n    - when: { kind: flag, flag: f }\n      text: Third.\n" +
                "- id: b\n  text: Second.\n  textVariants:\n    - when: { kind: flag, flag: f }\n      text: ''\n",
        )
        val expected = listOf("af_heart: Third.", "af_heart: Second.") to listOf("x, af_heart: 2 to read, 0 unchanged, 0 stale")

        // When
        narrate("x")
        val actual = read.toList() to counts()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the clips of texts that were all emptied are removed`() {
        // Given
        narrate("x")
        root.resolve("scenes.yaml").writeText("- id: a\n  text: ''\n")
        val expected = 0 to emptySet<String>()

        // When
        val actual = narrate("x") to clips().keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another voice's Ogg clip is kept and stays listed`() {
        // Given
        val other = "bm_george/0b.ogg"
        folder.resolve("bm_george").createDirectories()
        folder.resolve(other).writeText("OggS OpusHead")
        folder.resolve("index.yaml").writeText("version: 1\nclips:\n  $other: {scene: a, voice: bm_george, seconds: 1, model: $olderModel}\n")
        val expected = true to true

        // When
        narrate("x")
        val actual = folder.resolve(other).exists() to (other in clips())

        // Then
        assertEquals(expected, actual)
    }
}
