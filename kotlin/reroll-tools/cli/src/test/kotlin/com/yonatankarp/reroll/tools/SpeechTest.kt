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
        val actual = phonemes("Red, one.", american = true) { words, _ -> if (words == "Red") "rˈɛd" else "wˈʌn" }

        assertEquals("ɹˈɛd, wˈʌn.", actual)
    }

    @Test
    fun `a missing espeak-ng is named`() {
        val failed = assertFailsWith<ToolError> { espeak("a", "en", "no-such-espeak") }

        assertTrue(failed.message.orEmpty().startsWith("espeak-ng is needed"))
    }

    @Test
    fun `ffmpeg writes Ogg Opus, where it is installed`() {
        val installed = System.getenv("PATH").split(File.pathSeparator)
            .any { File(it, "ffmpeg").canExecute() || File(it, "ffmpeg.exe").canExecute() }
        if (!installed) return
        val clip = createTempDirectory("opus").resolve("a.ogg")

        FfmpegOpusEncoder().encode(FloatArray(SAMPLE_RATE), clip)

        val written = clip.readBytes().decodeToString()
        assertTrue(written.startsWith("OggS") && "OpusHead" in written)
    }
}
