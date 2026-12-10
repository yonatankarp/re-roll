package com.yonatankarp.reroll.headless

import com.yonatankarp.reroll.installed.DND_PLUGINS
import com.yonatankarp.reroll.installed.dndAdventures
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush as it ships, played under D&D by the bot with the rules' own tactics at each difficulty: every
// run plays to an end the story knows and replays the same, so the command line tells no failure and exits with 0.
class SmartBotOnDndTest {
    private fun failuresAt(difficulty: String): Pair<List<String>, Int> {
        val out = mutableListOf<String>()
        val code = botCommandLine(dndAdventures(repository, listOf(DND_PLUGINS)))
            .run(listOf("20", "goblin-ambush", "--smart", "--difficulty=$difficulty"), out::add) { out += "err $it" }
        return out.filter { it.startsWith("  Failures") || it.startsWith("err") } to code
    }

    @Test
    fun `twenty smart runs of the goblin ambush at each difficulty fail none`() {
        // Given
        val difficulties = listOf("story", "normal", "hard")
        val expected = difficulties.map { listOf("  Failures: 0") to 0 }

        // When
        val actual = difficulties.map(::failuresAt)

        // Then
        assertEquals(expected, actual)
    }
}
