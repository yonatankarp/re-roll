package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

class NumberedSeedsTest {
    @Test
    fun `seeds are numbered from nought after the prefix and a dash`() {
        // Given
        val seeds = NumberedSeeds("bot")
        val expected = listOf("bot-0", "bot-1", "bot-2").map(::Seed)

        // When
        val actual = List(3) { seeds.next() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another prefix numbers its own seeds from nought`() {
        // Given
        NumberedSeeds("bot").next()
        val seeds = NumberedSeeds("night")
        val expected = listOf("night-0", "night-1").map(::Seed)

        // When
        val actual = List(2) { seeds.next() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty prefix still gives a seed of a dash and a number`() {
        // Given
        val seeds = NumberedSeeds("")
        val expected = listOf("-0", "-1").map(::Seed)

        // When
        val actual = List(2) { seeds.next() }

        // Then
        assertEquals(expected, actual)
    }
}
