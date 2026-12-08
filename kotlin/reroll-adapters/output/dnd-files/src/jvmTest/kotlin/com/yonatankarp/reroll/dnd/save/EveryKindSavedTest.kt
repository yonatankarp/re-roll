package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// Each of the D&D rules' own kinds stored in a save and read back as it was.
class EveryKindSavedTest {
    @Test
    fun `a state holding every kind the state keeps reads back as it was`() {
        // Given
        val save = aSaveHolding(state = EVERY_STATE)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every step the rules run reads back as it was`() {
        // Given
        val save = aSaveHolding(frames = EVERY_FRAME)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every question the rules ask reads back as it was`() {
        // Given
        val save = aSaveHolding(resumes = EVERY_RESUME)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every effect a story makes the rules do reads back as it was`() {
        // Given
        val save = aSaveHolding(effects = EVERY_EFFECT_OF_A_STORY)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every event of the rules reads back as it was`() {
        // Given
        val save = aSaveHolding(events = EVERY_EVENT)
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
