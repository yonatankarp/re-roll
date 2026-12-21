package com.yonatankarp.reroll.application.port.input.shown

import kotlin.test.Test
import kotlin.test.assertEquals

class CardTest {
    @Test
    fun `a card keeps its lines as they were whatever becomes of the list given`() {
        // Given
        val lines = mutableListOf("12 gp")
        val card = Card("Found", Card.Icon.Coin, lines, "Purse: 12 gp")
        val expected = listOf("12 gp")

        // When
        lines += "Spell Scroll (Magic Missile)"
        val actual = card.lines

        // Then
        assertEquals(expected, actual)
    }
}
