package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import java.io.File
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
        val actual = Ambience.entries.associateWith { Mood.of(it, fighting = false, ended = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no music plays once the story is over`() {
        // Given
        val expected = Ambience.entries.associateWith { Mood.None }

        // When
        val actual = Ambience.entries.associateWith { Mood.of(it, fighting = false, ended = true) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight's music plays wherever the fight is`() {
        // Given
        val expected = Ambience.entries.associateWith { Mood.Combat }

        // When
        val actual = Ambience.entries.associateWith { Mood.of(it, fighting = true, ended = false) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no music plays once a fight has ended the story`() {
        // Given
        val expected = Ambience.entries.associateWith { Mood.None }

        // When
        val actual = Ambience.entries.associateWith { Mood.of(it, fighting = true, ended = true) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every mood's music is shipped and credited`() {
        // Given
        val expected = Mood.entries.mapNotNull { it.track }.map { "$it.ogg" }

        // When
        val credits = File(SOUNDS, "credits.json").readText()
        val actual = expected.filter { File(SOUNDS, it).isFile && "\"$it\"" in credits }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The game's own sounds, from the module's folder, where the tests run. */
        const val SOUNDS = "src/commonMain/composeResources/files/sounds"
    }
}
