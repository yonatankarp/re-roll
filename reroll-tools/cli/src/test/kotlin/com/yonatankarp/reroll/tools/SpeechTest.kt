package com.yonatankarp.reroll.tools

import com.yonatankarp.reroll.tools.narration.FfmpegOpusEncoder
import com.yonatankarp.reroll.tools.narration.SAMPLE_RATE
import com.yonatankarp.reroll.tools.narration.espeak
import com.yonatankarp.reroll.tools.narration.phonemes
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SpeechTest {
    @Test
    fun `punctuation is kept, and the sounds are written as the model knows them`() {
        // Given
        val expected = "ɹˈɛd, wˈʌn."
        val espeak = { words: String, _: String -> if (words == "Red") "rˈɛd" else "wˈʌn" }

        // When
        val actual = phonemes("Red, one.", american = true, espeak)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing espeak-ng is named`() {
        // Given
        val expected = "espeak-ng is needed"

        // When
        val actual = assertFailsWith<ToolError> { espeak("a", "en", "no-such-espeak") }.message.orEmpty().take(expected.length)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `espeak-ng reads to the last letter, where it is installed`() {
        // Given
        if (!installed("espeak-ng")) return
        val expected = "ˈoʊld ɹˈoʊzᵻz"

        // When
        val actual = espeak("old roses", "en-us")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ffmpeg writes Ogg Opus, where it is installed`() {
        // Given
        if (!installed("ffmpeg")) return
        val clip = createTempDirectory("opus").resolve("a.ogg")
        val expectedStart = "OggS"
        val expectedHeader = "OpusHead"

        // When
        FfmpegOpusEncoder().encode(FloatArray(SAMPLE_RATE), clip)
        val actual = clip.readBytes().decodeToString()
        val actualStart = actual.take(expectedStart.length)
        val actualHasHeader = expectedHeader in actual

        // Then
        assertEquals(expectedStart, actualStart)
        assertTrue(actualHasHeader)
    }

    private fun installed(program: String) = System.getenv("PATH").split(File.pathSeparator)
        .any { File(it, program).canExecute() || File(it, "$program.exe").canExecute() }
}
