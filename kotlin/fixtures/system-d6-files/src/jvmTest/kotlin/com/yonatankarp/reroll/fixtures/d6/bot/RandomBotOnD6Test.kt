package com.yonatankarp.reroll.fixtures.d6.bot

import kotlin.test.Test
import kotlin.test.assertEquals

// The random bot over the d6 packs as they ship and two small adventures: each run's answers, where it stopped and
// how, and the report of the runs, row for row as recorded. The bot's dice are seeded from each run's seed, so the
// same seed answers the same way.
class RandomBotOnD6Test {
    private fun groupsOf(adventure: String) = recorded.keys.filter { it.adventure == adventure }

    private fun played(groups: List<Played>) = groups.map(::botRows)

    @Test
    fun `runs of the goblin ambush answer and end as recorded at every limit and from either prefix`() {
        // Given
        val groups = groupsOf("goblin-ambush")
        val expected = groups.map(recorded::getValue)

        // When
        val actual = played(groups)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs of the haunted house answer and end as recorded at every limit and from either prefix`() {
        // Given
        val groups = groupsOf("haunted-house")
        val expected = groups.map(recorded::getValue)

        // When
        val actual = played(groups)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs of an adventure with a closed way come to a dead end as recorded`() {
        // Given
        val groups = groupsOf("dead-end")
        val expected = groups.map(recorded::getValue)

        // When
        val actual = played(groups)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs of an adventure that never ends are too long as recorded`() {
        // Given
        val groups = groupsOf("loop")
        val expected = groups.map(recorded::getValue)

        // When
        val actual = played(groups)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs of an adventure that ends where it starts end there and play the same again as recorded`() {
        // Given
        val groups = groupsOf("at-once")
        val expected = groups.map(recorded::getValue)

        // When
        val actual = played(groups)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the recordings hold every group the tests play`() {
        // Given
        val expected = listOf(5, 5, 1, 1, 1)

        // When
        val actual = listOf("goblin-ambush", "haunted-house", "dead-end", "loop", "at-once").map { groupsOf(it).size }

        // Then
        assertEquals(expected, actual)
    }
}
