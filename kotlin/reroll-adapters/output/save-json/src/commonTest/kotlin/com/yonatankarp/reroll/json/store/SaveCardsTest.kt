package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.json.fixtures.A_PLAYERS_CARD
import com.yonatankarp.reroll.json.fixtures.NOON
import kotlin.test.Test
import kotlin.test.assertEquals

// A save's card written as JSON and read back.
class SaveCardsTest {
    private val theRing = SaveCard(
        SaveCard.Kind.Autosave, NOON, "The Ring", PicturePath.of("plugins/adventures/the-ring/ring.webp"), "Ash · 9 of 12 Hit points", true, 7,
    )

    @Test
    fun `a card showing everything is read back as it was written`() {
        // Given
        val expected: SaveCard? = theRing

        // When
        val actual = SaveCards.read(SaveCards.write(theRing))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card showing nothing but who kept it and when is read back as it was written`() {
        // Given
        val expected: SaveCard? = A_PLAYERS_CARD

        // When
        val actual = SaveCards.read(SaveCards.write(A_PLAYERS_CARD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card is written with only what it shows`() {
        // Given
        val expected = """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false}"""

        // When
        val actual = SaveCards.write(A_PLAYERS_CARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card written with fields it does not know is read for those it does`() {
        // Given
        val expected: SaveCard? = A_PLAYERS_CARD

        // When
        val actual = SaveCards.read("""{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"level":3}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card with null for what it does not show is read as showing nothing there`() {
        // Given
        val expected: SaveCard? = A_PLAYERS_CARD

        // When
        val actual = SaveCards.read("""{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","scene":null,"picture":null,"hero":null,"ended":false}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text that is not a card is read as none`() {
        // Given
        val texts = listOf(
            "",
            "{\"kind\":\"manual\"",
            "[]",
            "\"manual\"",
            """{"savedAt":"2026-12-08T12:00:00Z","ended":false}""",
            """{"kind":"bookmark","savedAt":"2026-12-08T12:00:00Z","ended":false}""",
            """{"kind":"manual","ended":false}""",
            """{"kind":"manual","savedAt":"noon","ended":false}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z"}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":"false"}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":1}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"scene":" "}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"scene":3}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"picture":"../ring.webp"}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"hero":""}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"hero":["Ash"]}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":0}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":-1}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":2.5}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":"2"}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":true}""",
            """{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":[2]}""",
        )
        val expected = texts.map { null }

        // When
        val actual = texts.map { SaveCards.read(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card is written with the steps played after whether the story ended`() {
        // Given
        val expected = """{"kind":"autosave","savedAt":"2026-12-08T12:00:00Z","scene":"The Ring",""" +
            """"picture":"plugins/adventures/the-ring/ring.webp","hero":"Ash · 9 of 12 Hit points","ended":true,"steps":7}"""

        // When
        val actual = SaveCards.write(theRing)

        // Then
        assertEquals(expected, actual)
    }

    // The fewest steps a save can hold is its start alone.
    @Test
    fun `a card of the start alone is read back with its one step`() {
        // Given
        val expected: SaveCard? = A_PLAYERS_CARD.copy(steps = 1)

        // When
        val actual = SaveCards.read("""{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":1}""")

        // Then
        assertEquals(expected, actual)
    }

    // A card kept before the steps were counted on it still reads, with none counted.
    @Test
    fun `a card kept without its steps is read as counting none`() {
        // Given
        val expected: SaveCard? = A_PLAYERS_CARD

        // When
        val actual = SaveCards.read("""{"kind":"manual","savedAt":"2026-12-08T12:00:00Z","ended":false,"steps":null}""")

        // Then
        assertEquals(expected, actual)
    }
}
