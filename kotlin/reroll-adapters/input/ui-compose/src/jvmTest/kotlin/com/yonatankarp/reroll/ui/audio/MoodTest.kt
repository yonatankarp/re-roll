package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import kotlin.test.Test
import kotlin.test.assertEquals

class MoodTest {
    // One behaviour over every sound a place can have: the dark places' music is darker.
    @Test
    fun `the music under a scene is darker in a dark place`() {
        // Given
        val expected = mapOf(
            Ambience.Wind to Mood.Explore,
            Ambience.Cave to Mood.Tension,
            Ambience.Town to Mood.Explore,
            Ambience.Rain to Mood.Explore,
            Ambience.Storm to Mood.Tension,
            Ambience.Campfire to Mood.Explore,
            Ambience.Sea to Mood.Explore,
            Ambience.Swamp to Mood.Tension,
            Ambience.Temple to Mood.Tension,
            Ambience.Interior to Mood.Explore,
            Ambience.None to Mood.Explore,
        )

        // When
        val actual = Ambience.entries.associateWith { Mood.of(it, ended = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no music plays once the story is over`() {
        // Given
        val expected = Ambience.entries.associateWith { Mood.None }

        // When
        val actual = Ambience.entries.associateWith { Mood.of(it, ended = true) }

        // Then
        assertEquals(expected, actual)
    }
}
