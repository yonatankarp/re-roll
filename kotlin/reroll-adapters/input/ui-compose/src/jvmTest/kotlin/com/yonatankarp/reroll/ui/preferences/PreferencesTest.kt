package com.yonatankarp.reroll.ui.preferences

import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.frame.TextSize
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferencesTest {
    private val chosen = Preferences(
        TextSize.Huge,
        SoundSettings(volume = 0.25f, ambience = false, music = false, effects = false, narration = true),
        Preferences.Window(1440, 900),
    )

    @Test
    fun `preferences kept are read back as they were`() {
        // Given
        val expected = chosen

        // When
        val actual = Preferences.read(chosen.written())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each kind of sound kept is read back as its own`() {
        // Given
        val expected = Preferences(sound = SoundSettings(ambience = false, music = true, effects = false, narration = true))

        // When
        val actual = Preferences.read(expected.written())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing kept is the games own`() {
        // Given
        val expected = Preferences()

        // When
        val actual = Preferences.read("")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file of no preferences at all is the games own`() {
        // Given
        val expected = Preferences()

        // When
        val actual = Preferences.read("\u0000\u00FF\uFFFD garbled\n==\nvolume\n")

        // Then
        assertEquals(expected, actual)
    }

    // A value damaged first, in the middle and last: each is the game's own, and the rest are kept.
    @Test
    fun `a damaged preference is the games own and the rest are kept`() {
        // Given
        val expected = mapOf(
            "text-size=Enormous" to chosen.copy(textSize = TextSize.Regular),
            "volume=loud" to chosen.copy(sound = chosen.sound.copy(volume = SoundSettings().volume)),
            "volume=NaN" to chosen.copy(sound = chosen.sound.copy(volume = SoundSettings().volume)),
            "music=yes" to chosen.copy(sound = chosen.sound.copy(music = SoundSettings().music)),
            "narration=" to chosen.copy(sound = chosen.sound.copy(narration = SoundSettings().narration)),
            "window=1440x1000001" to chosen.copy(window = null),
            "window=wide" to chosen.copy(window = null),
        )

        // When
        val actual = expected.keys.associateWith { damaged ->
            val key = damaged.substringBefore('=')
            Preferences.read(chosen.written().lines().map { if (it.startsWith("$key=")) damaged else it }.joinToString("\n"))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a window's size beyond its ends is taken at the nearer one`() {
        // Given
        val expected = listOf(
            Preferences.Window(Preferences.Window.WIDEST, Preferences.Window.TALLEST),
            Preferences.Window(Preferences.Window.NARROWEST, Preferences.Window.SHORTEST),
            Preferences.Window(Preferences.Window.NARROWEST, 900),
        )

        // When
        val actual = listOf("window=100000x100000", "window=1x1", "window=0x900").map { Preferences.read(it).window }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a volume beyond its ends is taken at the nearer one`() {
        // Given
        val expected = listOf(1f, 0f)

        // When
        val actual = listOf("volume=1.5", "volume=-3").map { Preferences.read(it).sound.volume }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a preference written by hand with spaces around its equals sign is read`() {
        // Given
        val expected = 0.4f

        // When
        val actual = Preferences.read(" volume = 0.4 ").sound.volume

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a key the game does not know is passed over`() {
        // Given
        val expected = chosen

        // When
        val actual = Preferences.read("voice=bm_george\n" + chosen.written())

        // Then
        assertEquals(expected, actual)
    }
}
