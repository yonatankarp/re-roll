package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.EVERY_KIND
import com.yonatankarp.reroll.json.fixtures.aRunStartWith
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.json.fixtures.everyKind
import com.yonatankarp.reroll.json.fixtures.theRunStart
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

// A save holding every kind of input, event, frame and effect, written and read: each under its own name, every list
// in its order, the rule system's own things namespaced with its id.
class EveryKindTest {
    @Test
    fun `a save holding every kind is written as the json that names each kind in order`() {
        // Given
        val expected = Json.parseToJsonElement(EVERY_KIND)

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(everyKind).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the json naming every kind in order reads as the save it says`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyKind)

        // When
        val actual = boutSaves.read(SavedText(EVERY_KIND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save holding every kind reads back as it was written`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyKind)

        // When
        val actual = boutSaves.read(boutSaves.write(everyKind))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story with no scene no encounter ended and no end yet is written without them`() {
        // Given
        val expected = Json.parseToJsonElement(aSaveTextWith(listOf(aRunStartWith())).text)

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(theRunStart).text)

        // Then
        assertEquals(expected, actual)
    }
}
