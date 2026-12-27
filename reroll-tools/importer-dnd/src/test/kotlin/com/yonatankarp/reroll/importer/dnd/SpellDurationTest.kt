package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonLine
import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell's Duration line read as an entry writes its duration.
class SpellDurationTest {
    private val lines = SpellTexts("durations")

    private fun read(text: String): Value = parseDuration(text, "") ?: Value.Null

    @Test
    fun `an instant and a single round are named for what they are`() {
        // Given
        val names = listOf("instantaneous", "one round", "one round spelled out")
        val expected = lines.expectedFor(names)

        // When
        val actual = lines.readAll(names, ::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a special lasting one until dispelled and one sending the reader below keep their words`() {
        // Given
        val names = listOf("special", "until dispelled", "sends the reader below", "concentration that sends the reader below", "see below in capitals")
        val expected = lines.expectedFor(names)

        // When
        val actual = lines.readAll(names, ::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a count of rounds minutes hours or days is minutes with concentration where the line asks for it`() {
        // Given
        val names = listOf(
            "up to one round counts rounds",
            "concentration with a comma",
            "concentration without a comma",
            "concentration spelled out",
            "up to hours",
            "a plain hour",
            "days",
            "rounds in minutes",
            "a singular unit after a number",
            "leading zeros",
            "a number too long for an integer",
        )
        val expected = lines.expectedFor(names)

        // When
        val actual = lines.readAll(names, ::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that is none of these reads nothing`() {
        // Given
        val names = listOf(
            "concentration with no up to",
            "a unit the rules do not count",
            "permanent",
            "nothing",
            "one inside a word",
            "one before a longer word",
            "only the first one spelled out",
            "one right after a digit",
            "see below before other words",
        )
        val expected = lines.expectedFor(names)

        // When
        val actual = lines.readAll(names, ::read)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one round keeps the start of the next turn where the description names both ends`() {
        // Given an invented spell: its glow lasts until the end of your next turn, its ward until the start of it
        val both = "A glow clings to you until the end of your next turn. A ward guards you until the start of your next turn."
        val endOnly = "A glow clings to you until the End of Your Next Turn."

        // When
        val actual = listOf(both, endOnly).map { parseDuration("1 round", it) ?: Value.Null }

        // Then
        assertEquals("""[{"until":"yourNextTurnStart"},{"until":"yourNextTurnEnd"}]""", jsonLine(Value.Sequence(actual)))
    }
}
