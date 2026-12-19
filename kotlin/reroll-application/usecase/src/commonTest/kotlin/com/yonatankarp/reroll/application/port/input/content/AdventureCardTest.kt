package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import kotlin.test.Test
import kotlin.test.assertEquals

class AdventureCardTest {
    private val title = "Ambush on the Old Road"

    /** Why the card is refused, or null when it is made. */
    private fun refusal(build: () -> AdventureCard): String? = try {
        val _ = build()
        null
    } catch (refused: IllegalArgumentException) {
        refused.message
    }

    @Test
    fun `a card needs a title the player can read`() {
        // Given
        val expected = mapOf("" to "Adventure goblin-ambush needs a title", " " to "Adventure goblin-ambush needs a title", "A" to null)

        // When
        val actual = expected.keys.associateWith { refusal { AdventureCard(GOBLIN_AMBUSH, it, null, null, null) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card has a blurb with words in it or none`() {
        // Given
        val expected = mapOf(
            "" to "Adventure goblin-ambush has a blank blurb",
            "  " to "Adventure goblin-ambush has a blank blurb",
            "A short first adventure." to null,
            null to null,
        )

        // When
        val actual = expected.keys.associateWith { refusal { AdventureCard(GOBLIN_AMBUSH, title, it, null, null) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card has levels written out or none`() {
        // Given
        val expected = mapOf(
            "" to "Adventure goblin-ambush has blank levels",
            " " to "Adventure goblin-ambush has blank levels",
            "1-3" to null,
            null to null,
        )

        // When
        val actual = expected.keys.associateWith { refusal { AdventureCard(GOBLIN_AMBUSH, title, null, it, null) } }

        // Then
        assertEquals(expected, actual)
    }
}
