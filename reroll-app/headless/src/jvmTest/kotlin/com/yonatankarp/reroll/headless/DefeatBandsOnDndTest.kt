package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import kotlin.test.Test
import kotlin.test.assertEquals

// The shipped D&D adventures held to their defeat bands by the bot with D&D's tactics, and the bands themselves.
class DefeatBandsOnDndTest {
    @Test
    fun `the haunted house played smart at each difficulty stays within its bands`() {
        // Given
        val out = mutableListOf<String>()
        val expected = listOf(
            "Seeds after bot, endings not avoided",
            "ok   haunted-house story: 0.0% defeats (band 0-5%), 0 failures",
            "ok   haunted-house normal: 0.0% defeats (band 0-5%), 0 failures",
            "ok   haunted-house hard: 0.0% defeats (band 0-5%), 0 failures",
        ) to 0

        // When
        val code = dndBot(repository, DND_PLUGINS, listOf("20", "haunted-house", "--check"), out::add) { out += "err $it" }
        val actual = out.toList() to code

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bands are the goblin ambush's and the haunted house's at each difficulty`() {
        // Given
        val expected = listOf(
            "goblin-ambush story 0-10",
            "goblin-ambush normal 0-15",
            "goblin-ambush hard 0-25",
            "haunted-house story 0-5",
            "haunted-house normal 0-5",
            "haunted-house hard 0-5",
        )

        // When
        val actual = DND_DEFEAT_BANDS.map { "${it.adventure.value} ${it.difficulty.value} ${it.low}-${it.high}" }

        // Then
        assertEquals(expected, actual)
    }
}
