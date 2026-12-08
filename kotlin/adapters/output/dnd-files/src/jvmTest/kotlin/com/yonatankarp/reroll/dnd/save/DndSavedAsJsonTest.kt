package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// A save holding every D&D kind, written as the golden JSON committed beside these tests and read back from it.
class DndSavedAsJsonTest {
    @Test
    fun `a save holding every d&d kind is written as the golden json`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_KIND_AS_JSON)

        // When
        val actual = Json.parseToJsonElement(dndJsonSaves.write(EVERY_KIND).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the golden json reads as the save holding every d&d kind`() {
        // Given
        val expected = SaveFormat.Read.Saved(EVERY_KIND)

        // When
        val actual = dndJsonSaves.read(SavedText(EVERY_KIND_AS_JSON))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first golden json, written before events kept what they keep now, still reads as it was saved`() {
        // Given
        val expected = SaveFormat.Read.Saved(EVERY_KIND_AS_FIRST_SAVED)

        // When
        val actual = dndJsonSaves.read(SavedText(THE_FIRST_GOLDEN_JSON))

        // Then
        assertEquals(expected, actual)
    }
}
