package com.yonatankarp.reroll.run.start

import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.HouseRules
import com.yonatankarp.reroll.run.fixtures.caravan
import com.yonatankarp.reroll.run.state.Game
import com.yonatankarp.reroll.testing.d6.D6System
import kotlin.test.Test
import kotlin.test.assertEquals

class OpeningTest {
    // The opening rolls on the world dice only: the play dice stand where the seed puts them. A seed of a space or a
    // tab is a seed of its own, and so is one that differs only in a capital.
    @Test
    fun `a run plays the dice of its own seed untouched by its opening`() {
        // Given
        val game = Game(D6System, caravan())
        val expected = mapOf(
            "oasis" to RngState(592818419, 1302360290, 1878766062, -776551963),
            "Oasis" to RngState(-73281676, -1790759069, -1858241003, -1958254355),
            "wind" to RngState(-805651803, 1266123522, -2033934920, -84753384),
            " " to RngState(1708138526, 12998229, -1076295961, 2135412122),
            "\t" to RngState(-707758313, 2120806411, -1200709034, -942894843),
        )

        // When
        val actual = expected.keys.associateWith { game.opening(Seed(it), emptyMap()).state.dice }

        // Then
        assertEquals(expected, actual)
    }

    // Nothing has happened in the caravan yet: no scene entered, two water, the guide and the rival as they start.
    @Test
    fun `a runs story starts where the adventure begins`() {
        // Given
        val caravan = caravan()
        val expected = caravan.begin()

        // When
        val actual = Game(HouseRules(), caravan).opening(Seed("oasis"), emptyMap()).state.story

        // Then
        assertEquals(expected, actual)
    }

    // Everything the opening draws comes from the seed, so the same seed opens the same run.
    @Test
    fun `a run opened twice from one seed stands in the same place`() {
        // Given
        val game = Game(D6System, caravan())
        val expected = game.opening(Seed("oasis"), emptyMap()).state

        // When
        val actual = game.opening(Seed("oasis"), emptyMap()).state

        // Then
        assertEquals(expected, actual)
    }
}
