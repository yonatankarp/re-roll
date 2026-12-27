package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import kotlin.test.Test
import kotlin.test.assertEquals

class AmbienceGuessTest {
    @Test
    fun `the sound whose words a text names most is heard`() {
        // Given
        val expected = Ambience.Sea

        // When
        val actual = guessAmbience("The ship rocks on the waves under a storm.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `weather named as often as a place drowns it out`() {
        // Given
        val expected = Ambience.Storm

        // When
        val actual = guessAmbience("Thunder rolls over the harbour.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two places named as often the first listed is heard`() {
        // Given
        val expected = Ambience.Cave

        // When
        val actual = guessAmbience("A temple stands in the cave, its altar cold, its tunnels dark.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a word is found in any case`() {
        // Given
        val expected = Ambience.Storm

        // When
        val actual = guessAmbience("STORMY SKIES gather.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a word is found with any ending its stem allows`() {
        // Given
        val expected = Ambience.Rain

        // When
        val actual = guessAmbience("The drizzling rain keeps on raining.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a word is found only whole`() {
        // Given
        val expected = Ambience.Interior

        // When
        val actual = guessAmbience("They were brainstorming in the doorway.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door says indoors when nothing else says where`() {
        // Given
        val expected = Ambience.Interior

        // When
        val actual = guessAmbience("A door creaks somewhere.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a door gives way to any place the text names`() {
        // Given
        val expected = Ambience.Wind

        // When
        val actual = guessAmbience("A door opens onto the forest.")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text that names no place is quiet`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = guessAmbience("Nothing here at all.")

        // Then
        assertEquals(expected, actual)
    }

    // The long s folds to an s only under Unicode's case rules, which a word is not found by.
    @Test
    fun `only the plain latin letters fold their case`() {
        // Given
        val expected = Ambience.None

        // When
        val actual = guessAmbience("They reach the i\u017Fland at last.")

        // Then
        assertEquals(expected, actual)
    }
}
