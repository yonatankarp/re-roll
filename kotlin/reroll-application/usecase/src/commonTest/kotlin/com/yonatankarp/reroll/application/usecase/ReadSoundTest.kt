package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Recordings
import com.yonatankarp.reroll.application.port.input.sound.Sound
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadSoundTest {
    private val road = SoundPath.of("plugins/adventures/goblin-ambush/narration/af_heart/bbabfafd9dc0d.ogg")
    private val village = SoundPath.of("plugins/adventures/goblin-ambush/narration/af_heart/1d1166ccf3d52f.ogg")
    private val recordings = Recordings(mapOf(road to byteArrayOf(79, 103, 103, 83), village to byteArrayOf(1, 2)))

    @Test
    fun `a sound there is read as its bytes`() {
        // Given
        val expected = listOf<Byte>(79, 103, 103, 83)

        // When
        val actual = when (val sound = ReadSoundService(recordings)(road)) {
            is Sound.Found -> sound.bytes.toList()
            Sound.Missing -> emptyList()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound that is not there is missing`() {
        // Given
        val expected = Sound.Missing

        // When
        val actual = ReadSoundService(recordings)(SoundPath.of("plugins/adventures/goblin-ambush/narration/x.ogg"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sound is read from the path asked for`() {
        // Given
        val expected = listOf(village)

        // When
        ReadSoundService(recordings)(village)
        val actual = recordings.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sound found keeps its bytes whatever becomes of the array it was read from or handed out as`() {
        // Given
        val bytes = byteArrayOf(79, 103, 103, 83)
        val sound = Sound.Found(bytes)
        bytes.fill(0)
        sound.bytes.fill(0)
        val expected = listOf<Byte>(79, 103, 103, 83)

        // When
        val actual = sound.bytes.toList()

        // Then
        assertEquals(expected, actual)
    }
}
