package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The random bot's command line over the d6 packs as they ship tells what the old command line told for the same
// arguments, line for line, and exits as it did.
class BotOnD6Test {
    private fun ran(vararg args: String): Pair<List<String>, Int> {
        val out = mutableListOf<String>()
        val code = botCommandLine(theD6Packs()).run(args.toList(), out::add) { out += "err $it" }
        return out to code
    }

    @Test
    fun `forty runs of each d6 adventure are told as the old bot told them`() {
        // Given
        val expected = listOf(
            "goblin-ambush: 40 runs", "  Final scenes: {\"village\":24,\"safe-road\":16}", "  Party defeats: 0", "  Defeats by scene: {}",
            "  Unvisited scenes: none", "  Failures: 0",
            "haunted-house: 40 runs", "  Final scenes: {\"escape\":22,\"doors-seal\":18}", "  Party defeats: 0", "  Defeats by scene: {}",
            "  Unvisited scenes: none", "  Failures: 0",
        ) to 0

        // When
        val actual = ran("40")

        // Then
        assertEquals(expected, actual)
    }
}
