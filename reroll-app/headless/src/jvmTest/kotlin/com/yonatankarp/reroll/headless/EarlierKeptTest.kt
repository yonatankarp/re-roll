package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The earlier game's recordings of the D&D cases this game has recorded afresh, kept under testing/blackbox/earlier as
// the oracle DndBlackBoxPartsTest compares with (blackbox.md, section 4). A case whose earlier file went missing would
// be compared with this game's own recording, and agree with itself, so each is pinned here.
class EarlierKeptTest {
    @Test
    fun `the earlier games recording of every dnd case this game has recorded afresh is kept`() {
        // Given
        val expected = listOf(
            "goblin-ambush" to "map-move",
            "goblin-ambush" to "random-hard-bot-45",
            "goblin-ambush" to "random-normal-bot-2",
            "goblin-ambush" to "random-normal-bot-21",
            "goblin-ambush" to "random-story-bot-1",
            "goblin-ambush" to "rest-and-sheet",
            "goblin-ambush" to "save-load-in-combat",
            "goblin-ambush" to "smart-hard-bot-0",
            "goblin-ambush" to "smart-normal-bot-0",
            "goblin-ambush" to "smart-normal-bot-1",
            "goblin-ambush" to "smart-story-bot-0",
            "haunted-house" to "random-hard-bot-2",
            "haunted-house" to "random-story-bot-1",
            "haunted-house" to "restart",
            "haunted-house" to "smart-normal-bot-0",
        )

        // When
        val actual = keptCases("dnd", EARLIER)

        // Then
        assertEquals(expected, actual)
    }
}
